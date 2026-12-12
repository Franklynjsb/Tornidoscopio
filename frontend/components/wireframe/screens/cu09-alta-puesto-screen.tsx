"use client"

import { useEffect, useState } from "react"
import { useWireframe } from "@/lib/wireframe-context"
import { apiFetch, ApiError } from "@/lib/api"
import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { Label } from "@/components/ui/label"
import { Textarea } from "@/components/ui/textarea"
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card"
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table"
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog"
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select"
import { Plus, Trash2, AlertCircle, CheckCircle2 } from "lucide-react"
import { Alert, AlertDescription } from "@/components/ui/alert"

// Alineado con CompetenciaDTO, EmpresaDTO y CompetenciaRequeridaDTO en DiagramaDeClases.puml
export interface CompetenciaRequeridaDTO {
  idCompetencia: number
  nombreCompetencia: string
  puntajeMinimoRequerido: number
}

interface CompetenciaOption {
  id: number
  codigo: string
  nombre: string
}

interface EmpresaOption {
  id: number
  nombre: string
  cuit?: string
}

export function AltaPuestoScreen() {
  const { setCurrentScreen } = useWireframe()
  // PuestoDTO: id, codigo, nombre, descripcion, idEmpresa, nombreEmpresa
  const [codigo, setCodigo] = useState("")
  const [nombre, setNombre] = useState("")
  const [descripcion, setDescripcion] = useState("")
  const [idEmpresa, setIdEmpresa] = useState<string>("")
  const [competenciasRequeridas, setCompetenciasRequeridas] = useState<CompetenciaRequeridaDTO[]>([])

  const [empresas, setEmpresas] = useState<EmpresaOption[]>([])
  const [competencias, setCompetencias] = useState<CompetenciaOption[]>([])
  const [loadingCatalogs, setLoadingCatalogs] = useState(true)
  const [isSubmitting, setIsSubmitting] = useState(false)

  const [selectedIdCompetencia, setSelectedIdCompetencia] = useState<string>("")
  const [puntajeMinimoRequerido, setPuntajeMinimoRequerido] = useState("")

  const [errors, setErrors] = useState<string[]>([])
  const [showSuccess, setShowSuccess] = useState(false)
  const [duplicateMessage, setDuplicateMessage] = useState<string | null>(null)

  useEffect(() => {
    let active = true
    const loadCatalogs = async () => {
      setLoadingCatalogs(true)
      try {
        const [empresasData, competenciasData] = await Promise.all([
          apiFetch<EmpresaOption[]>("/empresas"),
          apiFetch<CompetenciaOption[]>("/competencias"),
        ])
        if (!active) return
        setEmpresas(empresasData || [])
        setCompetencias(competenciasData || [])
      } catch (err) {
        if (!active) return
        setErrors([
          err instanceof ApiError
            ? err.message
            : "No se pudieron cargar las empresas y competencias desde el servidor",
        ])
      } finally {
        if (active) setLoadingCatalogs(false)
      }
    }
    loadCatalogs()
    return () => {
      active = false
    }
  }, [])

  const handleAddCompetencia = () => {
    if (!selectedIdCompetencia || puntajeMinimoRequerido === "") return
    const idComp = Number(selectedIdCompetencia)
    const comp = competencias.find((c) => c.id === idComp)
    if (!comp) return
    if (competenciasRequeridas.some((c) => c.idCompetencia === idComp)) return

    const puntaje = parseFloat(puntajeMinimoRequerido)
    if (isNaN(puntaje) || puntaje < 0 || puntaje > 10) {
      setErrors(["La ponderación debe ser un número entre 0 y 10"])
      return
    }

    setErrors([])
    setCompetenciasRequeridas([
      ...competenciasRequeridas,
      {
        idCompetencia: comp.id,
        nombreCompetencia: comp.nombre,
        puntajeMinimoRequerido: puntaje,
      },
    ])
    setSelectedIdCompetencia("")
    setPuntajeMinimoRequerido("")
  }

  const handleRemoveCompetencia = (idCompetencia: number) => {
    setCompetenciasRequeridas(competenciasRequeridas.filter((c) => c.idCompetencia !== idCompetencia))
  }

  // Conecta con POST /api/puestos -> GestorPuestos.altaPuesto(PuestoDTO, List<CompetenciaRequeridaDTO>)
  const handleSubmit = async () => {
    const validationErrors: string[] = []
    if (!codigo.trim()) validationErrors.push("El campo Código es obligatorio")
    if (!nombre.trim()) validationErrors.push("El campo Nombre del Puesto es obligatorio")
    if (!descripcion.trim()) validationErrors.push("El campo Descripción es obligatorio")
    if (!idEmpresa) validationErrors.push("Debe seleccionar una Empresa")
    if (competenciasRequeridas.length === 0) {
      validationErrors.push("Debe agregar al menos una competencia requerida para el puesto")
    }

    if (validationErrors.length > 0) {
      setErrors(validationErrors)
      return
    }

    setErrors([])
    setIsSubmitting(true)
    try {
      await apiFetch("/puestos", {
        method: "POST",
        body: JSON.stringify({
          puesto: {
            codigo: codigo.trim().toUpperCase(),
            nombre: nombre.trim().toUpperCase(),
            descripcion: descripcion.trim().toUpperCase(),
            idEmpresa: Number(idEmpresa),
          },
          competencias: competenciasRequeridas.map((c) => ({
            idCompetencia: c.idCompetencia,
            puntajeMinimoRequerido: c.puntajeMinimoRequerido,
          })),
        }),
      })
      setShowSuccess(true)
    } catch (err) {
      if (err instanceof ApiError) {
        if (err.status === 409 || err.codigo === "PUESTO_DUPLICADO") {
          setDuplicateMessage(
            err.message || "El código y/o nombre del puesto ya existen en el sistema."
          )
        } else if (err.detalles && err.detalles.length > 0) {
          setErrors(err.detalles)
        } else {
          setErrors([err.message])
        }
      } else {
        setErrors(["No se pudo registrar el puesto. Verifique la conexión con el servidor."])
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
      setIdEmpresa("")
      setCompetenciasRequeridas([])
      setErrors([])
    } else {
      setCurrentScreen("dashboard")
    }
  }

  return (
    <div className="p-4 sm:p-6 space-y-5 sm:space-y-6">
      <div>
        <h1 className="text-xl sm:text-2xl font-bold text-foreground">Dar de Alta Puesto</h1>
        <p className="text-sm sm:text-base text-muted-foreground">
          Complete los datos del puesto y sus competencias requeridas
        </p>
      </div>

      {errors.length > 0 && (
        <Alert variant="destructive">
          <AlertCircle className="h-4 w-4" />
          <AlertDescription>
            <ul className="list-disc pl-4">
              {errors.map((error, i) => (
                <li key={i}>{error}</li>
              ))}
            </ul>
          </AlertDescription>
        </Alert>
      )}

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <Card>
          <CardHeader>
            <CardTitle>Datos del Puesto</CardTitle>
            <CardDescription>Todos los campos son obligatorios</CardDescription>
          </CardHeader>
          <CardContent className="space-y-4">
            <div className="space-y-2">
              <Label htmlFor="codigo">Código *</Label>
              <Input
                id="codigo"
                placeholder="Ej: PUE006"
                value={codigo}
                onChange={(e) => setCodigo(e.target.value.toUpperCase())}
                maxLength={20}
                className="uppercase"
              />
            </div>
            <div className="space-y-2">
              <Label htmlFor="nombre">Nombre del Puesto *</Label>
              <Input
                id="nombre"
                placeholder="Ej: DESARROLLADOR FULLSTACK"
                value={nombre}
                onChange={(e) => setNombre(e.target.value.toUpperCase())}
                maxLength={100}
                className="uppercase"
              />
            </div>
            <div className="space-y-2">
              <Label htmlFor="descripcion">Descripción *</Label>
              <Textarea
                id="descripcion"
                placeholder="Describa las responsabilidades y requisitos del puesto..."
                value={descripcion}
                onChange={(e) => setDescripcion(e.target.value.toUpperCase())}
                maxLength={500}
                className="uppercase min-h-[100px]"
              />
            </div>
            <div className="space-y-2">
              <Label htmlFor="empresa">Empresa *</Label>
              <Select value={idEmpresa} onValueChange={setIdEmpresa} disabled={loadingCatalogs}>
                <SelectTrigger id="empresa">
                  <SelectValue
                    placeholder={loadingCatalogs ? "Cargando empresas..." : "Seleccione una empresa"}
                  />
                </SelectTrigger>
                <SelectContent>
                  {empresas.map((emp) => (
                    <SelectItem key={emp.id} value={emp.id.toString()}>
                      {emp.nombre}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle>Características del Puesto</CardTitle>
            <CardDescription>
              Competencias requeridas y puntaje mínimo requerido (0 a 10)
            </CardDescription>
          </CardHeader>
          <CardContent className="space-y-4">
            <div className="flex flex-col sm:flex-row gap-3 sm:gap-2 sm:items-end">
              <div className="flex-1 min-w-0 space-y-2">
                <Label>Competencia</Label>
                <Select
                  value={selectedIdCompetencia}
                  onValueChange={setSelectedIdCompetencia}
                  disabled={loadingCatalogs}
                >
                  <SelectTrigger>
                    <SelectValue
                      placeholder={
                        loadingCatalogs ? "Cargando competencias..." : "Seleccione competencia"
                      }
                    />
                  </SelectTrigger>
                  <SelectContent>
                    {competencias
                      .filter((c) => !competenciasRequeridas.some((cr) => cr.idCompetencia === c.id))
                      .map((comp) => (
                        <SelectItem key={comp.id} value={comp.id.toString()}>
                          {comp.nombre}
                        </SelectItem>
                      ))}
                  </SelectContent>
                </Select>
              </div>
              <div className="flex items-end gap-2">
                <div className="flex-1 sm:w-32 space-y-2">
                  <Label>Puntaje Mín.</Label>
                  <Input
                    type="number"
                    min="0"
                    max="10"
                    step="0.5"
                    placeholder="0 - 10"
                    value={puntajeMinimoRequerido}
                    onChange={(e) => setPuntajeMinimoRequerido(e.target.value)}
                  />
                </div>
                <Button
                  type="button"
                  aria-label="Agregar competencia"
                  onClick={handleAddCompetencia}
                  disabled={!selectedIdCompetencia || puntajeMinimoRequerido === ""}
                >
                  <Plus className="h-4 w-4" aria-hidden="true" />
                </Button>
              </div>
            </div>

            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Competencia</TableHead>
                  <TableHead className="w-28 text-center">Puntaje Mín.</TableHead>
                  <TableHead className="w-16"></TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {competenciasRequeridas.map((comp) => (
                  <TableRow key={comp.idCompetencia}>
                    <TableCell>{comp.nombreCompetencia}</TableCell>
                    <TableCell className="text-center font-mono">
                      {comp.puntajeMinimoRequerido.toFixed(1)}
                    </TableCell>
                    <TableCell>
                      <Button
                        size="sm"
                        variant="ghost"
                        className="text-destructive"
                        onClick={() => handleRemoveCompetencia(comp.idCompetencia)}
                      >
                        <Trash2 className="h-4 w-4" />
                      </Button>
                    </TableCell>
                  </TableRow>
                ))}
                {competenciasRequeridas.length === 0 && (
                  <TableRow>
                    <TableCell colSpan={3} className="text-center text-muted-foreground py-4">
                      No hay competencias asignadas
                    </TableCell>
                  </TableRow>
                )}
              </TableBody>
            </Table>
            <p className="text-xs text-muted-foreground">
              * Cada competencia puede existir una sola vez para cada puesto
            </p>
          </CardContent>
        </Card>
      </div>

      <div className="flex flex-col-reverse sm:flex-row sm:justify-end gap-2">
        <Button variant="outline" className="w-full sm:w-auto" onClick={() => setCurrentScreen("dashboard")} disabled={isSubmitting}>
          Cancelar
        </Button>
        <Button className="w-full sm:w-auto" onClick={handleSubmit} disabled={isSubmitting}>
          {isSubmitting ? "Guardando..." : "Aceptar"}
        </Button>
      </div>

      {/* Dialog de éxito */}
      <Dialog open={showSuccess} onOpenChange={setShowSuccess}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle className="flex items-center gap-2 text-green-600">
              <CheckCircle2 className="h-5 w-5" />
              Puesto Creado
            </DialogTitle>
            <DialogDescription>
              El puesto <strong>{nombre}</strong> se ha creado correctamente. ¿Desea cargar otro?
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

      {/* Dialog de error - código/nombre duplicado */}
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
              Error de Validación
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
