"use client"

import { useState, type ChangeEvent } from "react"
import { useWireframe } from "@/lib/wireframe-context"
import { API_BASE_URL, type ApiErrorResponse } from "@/lib/api"
import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { Label } from "@/components/ui/label"
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card"
import { Alert, AlertDescription } from "@/components/ui/alert"
import { Badge } from "@/components/ui/badge"
import { AlertCircle, CheckCircle2, FileSpreadsheet, Upload, UserPlus, UserCheck, UserMinus } from "lucide-react"

// Alineado con ResultadoImportacionDTO en DiagramaDeClases.puml:
// - candidatosCreados: Integer
// - candidatosActualizados: Integer
// - candidatosEliminados: Integer
export interface ResultadoImportacionDTO {
  candidatosCreados: number
  candidatosActualizados: number
  candidatosEliminados: number
}

export function ImportarCandidatosScreen() {
  const { setCurrentScreen } = useWireframe()
  const [selectedFile, setSelectedFile] = useState<File | null>(null)
  const [isLoading, setIsLoading] = useState(false)
  const [errorMsg, setErrorMsg] = useState<string | null>(null)
  const [resultado, setResultado] = useState<ResultadoImportacionDTO | null>(null)

  const handleFile = (event: ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0]
    setErrorMsg(null)
    setResultado(null)
    if (!file) {
      setSelectedFile(null)
      return
    }
    if (!file.name.toLowerCase().endsWith(".csv")) {
      setErrorMsg("El formato del archivo no es válido. Debe seleccionar un archivo .csv")
      setSelectedFile(null)
      return
    }
    setSelectedFile(file)
  }

  // Conecta con POST /api/candidatos/importar -> ImportadorCandidatos.importarCandidatos(a: File): ResultadoImportacionDTO
  const handleImportar = async () => {
    if (!selectedFile) {
      setErrorMsg("Debe seleccionar un archivo CSV antes de importar.")
      return
    }
    setErrorMsg(null)
    setResultado(null)
    setIsLoading(true)
    try {
      const formData = new FormData()
      formData.append("file", selectedFile)

      const response = await fetch(`${API_BASE_URL}/candidatos/importar`, {
        method: "POST",
        body: formData,
      })

      if (!response.ok) {
        let errorBody: ApiErrorResponse | null = null
        try {
          errorBody = (await response.json()) as ApiErrorResponse
        } catch {
          // ignore if body is not json
        }
        throw new Error(errorBody?.mensaje || `Error HTTP ${response.status}`)
      }

      const data = (await response.json()) as ResultadoImportacionDTO
      setResultado(data)
    } catch (err) {
      setErrorMsg(
        err instanceof Error ? err.message : "No se pudo importar el archivo de candidatos"
      )
    } finally {
      setIsLoading(false)
    }
  }

  return (
    <div className="p-4 sm:p-6 space-y-5 sm:space-y-6">
      <div>
        <h1 className="text-xl sm:text-2xl font-bold text-foreground">Importar Candidatos</h1>
        <p className="text-sm sm:text-base text-muted-foreground">
          Importe candidatos desde el archivo CSV proveniente del Sistema de Gestión de Candidatos y CV
        </p>
      </div>

      {errorMsg && (
        <Alert variant="destructive">
          <AlertCircle className="h-4 w-4" />
          <AlertDescription>{errorMsg}</AlertDescription>
        </Alert>
      )}

      <Card>
        <CardHeader>
          <CardTitle>Archivo de Candidatos</CardTitle>
          <CardDescription>
            Archivo CSV UTF-8 separado por punto y coma (<code>;</code>) con cabecera y 11 columnas:
            nroCandidato; apellido; nombre; nroDocumento; tipoDocumento (DNI/LC/LE/PP); fechaNacimiento (aaaa-mm-dd);
            genero (H/M); nacionalidad; email; escolaridad; eliminado (true/false).
          </CardDescription>
        </CardHeader>
        <CardContent className="space-y-5">
          <div className="rounded-xl border-2 border-dashed border-border bg-muted/40 p-5 sm:p-8 text-center">
            <Upload className="mx-auto mb-3 h-9 w-9 text-primary" aria-hidden="true" />
            <Label htmlFor="candidate-file" className="block cursor-pointer font-medium text-foreground">
              Seleccionar archivo CSV de candidatos
            </Label>
            <p className="mt-1 text-sm text-muted-foreground">Formato admitido: .csv (separado por ;)</p>
            <Input
              id="candidate-file"
              type="file"
              accept=".csv"
              className="mx-auto mt-4 w-full max-w-xs"
              onChange={handleFile}
            />
          </div>

          {selectedFile && (
            <div className="flex flex-wrap items-center gap-2 sm:gap-3 rounded-lg border p-3">
              <FileSpreadsheet className="h-5 w-5 shrink-0 text-primary" aria-hidden="true" />
              <span className="min-w-0 flex-1 truncate text-sm font-medium">{selectedFile.name}</span>
              <Badge variant="secondary" className="shrink-0">Listo para procesar</Badge>
            </div>
          )}

          {resultado && (
            <div className="space-y-4">
              <Alert className="border-green-200 bg-green-50 text-green-900">
                <CheckCircle2 className="h-4 w-4 text-green-600" />
                <AlertDescription>
                  Importación finalizada con éxito.
                </AlertDescription>
              </Alert>

              <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
                <Card>
                  <CardContent className="pt-6 flex items-center gap-3">
                    <div className="p-2.5 rounded-lg bg-green-100 text-green-700">
                      <UserPlus className="h-5 w-5" />
                    </div>
                    <div>
                      <p className="text-2xl font-bold">{resultado.candidatosCreados}</p>
                      <p className="text-xs text-muted-foreground">Candidatos Creados</p>
                    </div>
                  </CardContent>
                </Card>

                <Card>
                  <CardContent className="pt-6 flex items-center gap-3">
                    <div className="p-2.5 rounded-lg bg-blue-100 text-blue-700">
                      <UserCheck className="h-5 w-5" />
                    </div>
                    <div>
                      <p className="text-2xl font-bold">{resultado.candidatosActualizados}</p>
                      <p className="text-xs text-muted-foreground">Candidatos Actualizados</p>
                    </div>
                  </CardContent>
                </Card>

                <Card>
                  <CardContent className="pt-6 flex items-center gap-3">
                    <div className="p-2.5 rounded-lg bg-amber-100 text-amber-700">
                      <UserMinus className="h-5 w-5" />
                    </div>
                    <div>
                      <p className="text-2xl font-bold">{resultado.candidatosEliminados}</p>
                      <p className="text-xs text-muted-foreground">Candidatos Eliminados (Baja lógica)</p>
                    </div>
                  </CardContent>
                </Card>
              </div>
            </div>
          )}

          <div className="flex flex-col-reverse sm:flex-row sm:justify-end gap-2 border-t pt-4">
            <Button
              variant="outline"
              className="w-full sm:w-auto"
              disabled={isLoading}
              onClick={() => {
                setSelectedFile(null)
                setResultado(null)
                setErrorMsg(null)
                setCurrentScreen("dashboard")
              }}
            >
              Cancelar
            </Button>
            <Button className="w-full sm:w-auto" onClick={handleImportar} disabled={!selectedFile || isLoading}>
              {isLoading ? "Importando..." : "Importar Candidatos"}
            </Button>
          </div>
        </CardContent>
      </Card>
    </div>
  )
}
