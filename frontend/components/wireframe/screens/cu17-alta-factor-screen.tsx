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
import { AlertCircle, CheckCircle2 } from "lucide-react"
import { Alert, AlertDescription } from "@/components/ui/alert"

// Alineado con FactorDTO y GestorFactores.alta(dto: FactorDTO) en DiagramaDeClases.puml:
// - id: Long
// - nombre: String
// - descripcion: String
// - nroOrden: Integer
// - idCompetencia: Long
// - nombreCompetencia: String
interface CompetenciaOption {
  id: number
  codigo: string
  nombre: string
}

export function AltaFactorScreen() {
  const { setCurrentScreen } = useWireframe()
  const [competencias, setCompetencias] = useState<CompetenciaOption[]>([])
  const [loadingCompetencias, setLoadingCompetencias] = useState(true)

  const [idCompetencia, setIdCompetencia] = useState("")
  const [nombre, setNombre] = useState("")
  const [descripcion, setDescripcion] = useState("")
  const [nroOrden, setNroOrden] = useState("1")

  const [errors, setErrors] = useState<string[]>([])
  const [conflictMessage, setConflictMessage] = useState<string | null>(null)
  const [showSuccess, setShowSuccess] = useState(false)
  const [isSubmitting, setIsSubmitting] = useState(false)

  useEffect(() => {
    let active = true
    const loadCompetencias = async () => {
      setLoadingCompetencias(true)
      try {
        const data = await apiFetch<CompetenciaOption[]>("/competencias")
        if (!active) return
        setCompetencias(data || [])
      } catch (err) {
        if (!active) return
        setErrors([
          err instanceof ApiError
            ? err.message
            : "No se pudieron cargar las competencias desde el servidor",
        ])
      } finally {
        if (active) setLoadingCompetencias(false)
      }
    }
    loadCompetencias()
    return () => {
      active = false
    }
  }, [])

  // Conecta con POST /api/factores -> GestorFactores.alta(dto: FactorDTO)
  const handleSubmit = async () => {
    const validationErrors: string[] = []
    if (!idCompetencia) validationErrors.push("Debe seleccionar una Competencia asociada")
    if (!nombre.trim()) validationErrors.push("El campo Nombre del Factor es obligatorio")
    if (!descripcion.trim()) validationErrors.push("El campo Descripción es obligatorio")
    const parsedOrden = Number(nroOrden)
    if (!nroOrden || !Number.isInteger(parsedOrden) || parsedOrden < 1) {
      validationErrors.push("El Número de Orden debe ser un entero mayor o igual a 1")
    }

    if (validationErrors.length > 0) {
      setErrors(validationErrors)
      return
    }

    setErrors([])
    setIsSubmitting(true)
    try {
      await apiFetch("/factores", {
        method: "POST",
        body: JSON.stringify({
          idCompetencia: Number(idCompetencia),
          nombre: nombre.trim().toUpperCase(),
          descripcion: descripcion.trim().toUpperCase(),
          nroOrden: parsedOrden,
        }),
      })
      setShowSuccess(true)
    } catch (err) {
      if (err instanceof ApiError) {
        if (
          err.status === 409 ||
          err.codigo === "FACTOR_DUPLICADO" ||
          err.codigo === "ORDEN_DUPLICADO"
        ) {
          setConflictMessage(
            err.message || "Ya existe un factor con ese nombre o número de orden."
          )
        } else if (err.detalles && err.detalles.length > 0) {
          setErrors(err.detalles)
        } else {
          setErrors([err.message])
        }
      } else {
        setErrors(["No se pudo registrar el factor. Verifique la conexión con el servidor."])
      }
    } finally {
      setIsSubmitting(false)
    }
  }

  const handleSuccessResponse = (continueAdding: boolean) => {
    setShowSuccess(false)
    if (continueAdding) {
      setNombre("")
      setDescripcion("")
      setNroOrden((prev) => String((Number(prev) || 1) + 1))
      setErrors([])
    } else {
      setCurrentScreen("dashboard")
    }
  }

  return (
    <div className="p-4 sm:p-6 space-y-5 sm:space-y-6 max-w-3xl">
      <div>
        <h1 className="text-xl sm:text-2xl font-bold text-foreground">Dar de Alta Factor</h1>
        <p className="text-sm sm:text-base text-muted-foreground">
          Asocie un nuevo factor a una competencia existente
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
          <CardTitle>Datos del Factor</CardTitle>
          <CardDescription>Todos los campos marcados con * son obligatorios</CardDescription>
        </CardHeader>
        <CardContent className="space-y-4">
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
            <div className="sm:col-span-2 space-y-2">
              <Label>Competencia Asociada *</Label>
              <Select
                value={idCompetencia}
                onValueChange={setIdCompetencia}
                disabled={loadingCompetencias}
              >
                <SelectTrigger>
                  <SelectValue
                    placeholder={
                      loadingCompetencias ? "Cargando competencias..." : "Seleccione una competencia"
                    }
                  />
                </SelectTrigger>
                <SelectContent>
                  {competencias.map((comp) => (
                    <SelectItem key={comp.id} value={comp.id.toString()}>
                      {comp.codigo} - {comp.nombre}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>

            <div className="space-y-2">
              <Label htmlFor="nro-orden">Número de Orden *</Label>
              <Input
                id="nro-orden"
                type="number"
                min={1}
                step={1}
                value={nroOrden}
                onChange={(e) => setNroOrden(e.target.value)}
              />
            </div>
          </div>

          <div className="space-y-2">
            <Label htmlFor="nombre-factor">Nombre del Factor *</Label>
            <Input
              id="nombre-factor"
              placeholder="Ej: ESCUCHA ACTIVA"
              value={nombre}
              onChange={(e) => setNombre(e.target.value.toUpperCase())}
              maxLength={150}
              className="uppercase"
            />
          </div>

          <div className="space-y-2">
            <Label htmlFor="desc-factor">Descripción *</Label>
            <Textarea
              id="desc-factor"
              placeholder="Describa qué evalúa este factor dentro de la competencia..."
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
              Factor Creado
            </DialogTitle>
            <DialogDescription>
              El factor <strong>{nombre}</strong> se ha registrado correctamente. ¿Desea cargar otro?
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
        open={conflictMessage !== null}
        onOpenChange={(open) => {
          if (!open) setConflictMessage(null)
        }}
      >
        <DialogContent>
          <DialogHeader>
            <DialogTitle className="flex items-center gap-2 text-destructive">
              <AlertCircle className="h-5 w-5" />
              Error de Validación
            </DialogTitle>
            <DialogDescription>
              {conflictMessage}
            </DialogDescription>
          </DialogHeader>
          <DialogFooter>
            <Button onClick={() => setConflictMessage(null)}>Aceptar</Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  )
}
