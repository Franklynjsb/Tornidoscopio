"use client"

import { useState } from "react"
import { useWireframe } from "@/lib/wireframe-context"
import { apiFetch, ApiError } from "@/lib/api"
import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { Label } from "@/components/ui/label"
import { Textarea } from "@/components/ui/textarea"
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card"
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog"
import { AlertCircle, CheckCircle2 } from "lucide-react"
import { Alert, AlertDescription } from "@/components/ui/alert"

// Alineado con CompetenciaDTO y GestorCompetencias.alta(dto: CompetenciaDTO) en DiagramaDeClases.puml:
// - id: Long
// - codigo: String
// - nombre: String
// - descripcion: String
export function AltaCompetenciaScreen() {
  const { setCurrentScreen } = useWireframe()
  const [codigo, setCodigo] = useState("")
  const [nombre, setNombre] = useState("")
  const [descripcion, setDescripcion] = useState("")
  const [errors, setErrors] = useState<string[]>([])
  const [duplicateMessage, setDuplicateMessage] = useState<string | null>(null)
  const [showSuccess, setShowSuccess] = useState(false)
  const [isSubmitting, setIsSubmitting] = useState(false)

  // Conecta con POST /api/competencias -> GestorCompetencias.alta(dto: CompetenciaDTO)
  const handleSubmit = async () => {
    const validationErrors: string[] = []
    if (!codigo.trim()) validationErrors.push("El campo Código es obligatorio")
    if (!nombre.trim()) validationErrors.push("El campo Nombre de la Competencia es obligatorio")
    if (!descripcion.trim()) validationErrors.push("El campo Descripción es obligatorio")

    if (validationErrors.length > 0) {
      setErrors(validationErrors)
      return
    }

    setErrors([])
    setIsSubmitting(true)
    try {
      await apiFetch("/competencias", {
        method: "POST",
        body: JSON.stringify({
          codigo: codigo.trim().toUpperCase(),
          nombre: nombre.trim().toUpperCase(),
          descripcion: descripcion.trim().toUpperCase(),
        }),
      })
      setShowSuccess(true)
    } catch (err) {
      if (err instanceof ApiError) {
        if (err.status === 409 || err.codigo === "COMPETENCIA_DUPLICADA") {
          setDuplicateMessage(
            err.message || "Ya existe una competencia con el código o nombre ingresado."
          )
        } else if (err.detalles && err.detalles.length > 0) {
          setErrors(err.detalles)
        } else {
          setErrors([err.message])
        }
      } else {
        setErrors(["No se pudo registrar la competencia. Verifique la conexión con el servidor."])
      }
    } finally {
      setIsSubmitting(false)
    }
  }

  const handleSuccessResponse = (continueAdding: boolean) => {
    setShowSuccess(false)
    if (continueAdding) {
      setCodigo("")
      setNombre("")
      setDescripcion("")
      setErrors([])
    } else {
      setCurrentScreen("dashboard")
    }
  }

  return (
    <div className="p-4 sm:p-6 space-y-5 sm:space-y-6 max-w-3xl">
      <div>
        <h1 className="text-xl sm:text-2xl font-bold text-foreground">Dar de Alta Competencia</h1>
        <p className="text-sm sm:text-base text-muted-foreground">
          Registre una nueva competencia en el catálogo
        </p>
      </div>

      {errors.length > 0 && (
        <Alert variant="destructive">
          <AlertCircle className="h-4 w-4" />
          <AlertDescription>
            <ul className="list-disc pl-4">
              {errors.map((err, i) => (
                <li key={i}>{err}</li>
              ))}
            </ul>
          </AlertDescription>
        </Alert>
      )}

      <Card>
        <CardHeader>
          <CardTitle>Datos de la Competencia</CardTitle>
          <CardDescription>Todos los campos marcados con * son obligatorios</CardDescription>
        </CardHeader>
        <CardContent className="space-y-4">
          <div className="space-y-2">
            <Label htmlFor="codigo-comp">Código *</Label>
            <Input
              id="codigo-comp"
              placeholder="Ej: COMP006"
              value={codigo}
              onChange={(e) => setCodigo(e.target.value.toUpperCase())}
              maxLength={50}
              className="uppercase"
            />
          </div>

          <div className="space-y-2">
            <Label htmlFor="nombre-comp">Nombre de la Competencia *</Label>
            <Input
              id="nombre-comp"
              placeholder="Ej: PENSAMIENTO ANALITICO"
              value={nombre}
              onChange={(e) => setNombre(e.target.value.toUpperCase())}
              maxLength={150}
              className="uppercase"
            />
          </div>

          <div className="space-y-2">
            <Label htmlFor="desc-comp">Descripción *</Label>
            <Textarea
              id="desc-comp"
              placeholder="Describa el alcance y comportamiento esperado de esta competencia..."
              value={descripcion}
              onChange={(e) => setDescripcion(e.target.value.toUpperCase())}
              maxLength={500}
              className="uppercase min-h-[100px]"
            />
          </div>

          <div className="flex flex-col-reverse sm:flex-row sm:justify-end gap-2 pt-4 border-t">
            <Button variant="outline" className="w-full sm:w-auto" onClick={() => setCurrentScreen("dashboard")} disabled={isSubmitting}>
              Cancelar
            </Button>
            <Button className="w-full sm:w-auto" onClick={handleSubmit} disabled={isSubmitting}>
              {isSubmitting ? "Guardando..." : "Aceptar"}
            </Button>
          </div>
        </CardContent>
      </Card>

      <Dialog open={showSuccess} onOpenChange={setShowSuccess}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle className="flex items-center gap-2 text-green-600">
              <CheckCircle2 className="h-5 w-5" />
              Competencia Creada
            </DialogTitle>
            <DialogDescription>
              La competencia <strong>{nombre}</strong> se ha creado correctamente. ¿Desea cargar otra?
            </DialogDescription>
          </DialogHeader>
          <DialogFooter>
            <Button variant="outline" onClick={() => handleSuccessResponse(false)}>
              NO
            </Button>
            <Button onClick={() => handleSuccessResponse(true)}>SI</Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      <Dialog
        open={duplicateMessage !== null}
        onOpenChange={(open) => {
          if (!open) setDuplicateMessage(null)
        }}
      >
        <DialogContent>
          <DialogHeader>
            <DialogTitle className="flex items-center gap-2 text-destructive">
              <AlertCircle className="h-5 w-5" />
              Competencia Duplicada
            </DialogTitle>
            <DialogDescription>
              {duplicateMessage}
            </DialogDescription>
          </DialogHeader>
          <DialogFooter>
            <Button onClick={() => setDuplicateMessage(null)}>Aceptar</Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  )
}
