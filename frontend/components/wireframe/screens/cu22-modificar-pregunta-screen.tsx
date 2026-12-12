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
import { AlertCircle, CheckCircle2 } from "lucide-react"
import { Alert, AlertDescription } from "@/components/ui/alert"

interface CompetenciaDTO {
  id: number
  codigo: string
  nombre: string
  descripcion: string
}

interface FactorDTO {
  id: number
  nombre: string
  descripcion: string
  nroOrden: number
  idCompetencia: number
  nombreCompetencia: string
}

interface ItemOpcionDTO {
  id: number
  ordenVisualizacion: number
  descripcion: string
}

interface OpcionRespuestaDTO {
  id: number
  nombre: string
  descripcion: string
  items: ItemOpcionDTO[]
}

interface PreguntaOpcionDTO {
  idItemOpcion: number
  ponderacion: number
}

interface PreguntaDetalleDTO {
  id: number
  nombre: string
  enunciado: string
  descripcion?: string
  nombreCompetencia: string
  nombreFactor: string
  idFactor: number
  idOpcionRespuesta: number
  opciones?: PreguntaOpcionDTO[]
}

const MAX_LEN_NOMBRE = 150

export function ModificarPreguntaScreen() {
  const { setCurrentScreen, selectedPreguntaId, setSelectedPreguntaId } = useWireframe()
  const [competencias, setCompetencias] = useState<CompetenciaDTO[]>([])
  const [factores, setFactores] = useState<FactorDTO[]>([])
  const [opcionesRespuesta, setOpcionesRespuesta] = useState<OpcionRespuestaDTO[]>([])

  const [idCompetencia, setIdCompetencia] = useState("")
  const [idFactor, setIdFactor] = useState("")
  const [nombre, setNombre] = useState("")
  const [enunciado, setEnunciado] = useState("")
  const [descripcion, setDescripcion] = useState("")
  const [idOpcionRespuesta, setIdOpcionRespuesta] = useState("")
  const [ponderaciones, setPonderaciones] = useState<Record<number, string>>({})

  const [isLoading, setIsLoading] = useState(true)
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [validationMessages, setValidationMessages] = useState<string[]>([])
  const [showSuccess, setShowSuccess] = useState(false)
  const [duplicateMessage, setDuplicateMessage] = useState<string | null>(null)
  const [showPonderacionError, setShowPonderacionError] = useState(false)

  // CU22 - Carga inicial de catálogos y datos actuales de la pregunta seleccionada
  useEffect(() => {
    if (!selectedPreguntaId) {
      setIsLoading(false)
      setValidationMessages(["No se seleccionó ninguna pregunta para modificar."])
      return
    }

    let cancelled = false
    setIsLoading(true)
    setValidationMessages([])

    Promise.all([
      apiFetch<CompetenciaDTO[]>("/competencias"),
      apiFetch<OpcionRespuestaDTO[]>("/opciones-respuesta"),
      apiFetch<PreguntaDetalleDTO>(`/preguntas/${selectedPreguntaId}`),
    ])
      .then(([comps, opcs, pregunta]) => {
        if (cancelled) return
        setCompetencias(comps)
        setOpcionesRespuesta(opcs)

        setNombre(pregunta.nombre || "")
        setEnunciado(pregunta.enunciado || "")
        setDescripcion(pregunta.descripcion || "")
        setIdFactor(pregunta.idFactor ? pregunta.idFactor.toString() : "")
        setIdOpcionRespuesta(pregunta.idOpcionRespuesta ? pregunta.idOpcionRespuesta.toString() : "")

        const compEncontrada = comps.find((c) => c.nombre === pregunta.nombreCompetencia)
        if (compEncontrada) {
          setIdCompetencia(compEncontrada.id.toString())
        }

        const mapaPonderaciones: Record<number, string> = {}
        for (const opc of pregunta.opciones || []) {
          mapaPonderaciones[opc.idItemOpcion] = opc.ponderacion.toString()
        }
        setPonderaciones(mapaPonderaciones)
      })
      .catch((err) => {
        if (cancelled) return
        if (err instanceof ApiError) {
          setValidationMessages([err.message])
        } else {
          setValidationMessages([
            "No se pudo conectar con el servidor backend para cargar los datos de la pregunta.",
          ])
        }
      })
      .finally(() => {
        if (!cancelled) setIsLoading(false)
      })

    return () => {
      cancelled = true
    }
  }, [selectedPreguntaId])

  // Cargar factores cuando se establece o cambia la competencia
  useEffect(() => {
    if (!idCompetencia) {
      setFactores([])
      return
    }
    apiFetch<FactorDTO[]>(`/competencias/${idCompetencia}/factores`)
      .then(setFactores)
      .catch(() => setFactores([]))
  }, [idCompetencia])

  const selectedOpcionRespuesta = opcionesRespuesta.find((o) => o.id === Number(idOpcionRespuesta))

  const handlePonderacionChange = (idItemOpcion: number, value: string) => {
    setPonderaciones({ ...ponderaciones, [idItemOpcion]: value })
  }

  const calculateTotalPonderacion = () => {
    return (selectedOpcionRespuesta?.items || []).reduce(
      (sum, item) => sum + (parseFloat(ponderaciones[item.id] || "0") || 0),
      0
    )
  }

  // CU22 - Enviar modificación a PUT /api/preguntas/{id}
  const handleSubmit = async () => {
    if (!selectedPreguntaId) return

    setValidationMessages([])
    setDuplicateMessage(null)

    const listaPreguntaOpcionDTO = (selectedOpcionRespuesta?.items || []).map((item) => ({
      idItemOpcion: item.id,
      ponderacion:
        ponderaciones[item.id] !== undefined && ponderaciones[item.id] !== ""
          ? parseFloat(ponderaciones[item.id])
          : 0.0,
    }))

    setIsSubmitting(true)
    try {
      await apiFetch(`/preguntas/${selectedPreguntaId}`, {
        method: "PUT",
        body: JSON.stringify({
          pregunta: {
            nombre: nombre.trim(),
            enunciado: enunciado.trim(),
            descripcion: descripcion.trim(),
            idFactor: idFactor ? Number(idFactor) : null,
            idOpcionRespuesta: idOpcionRespuesta ? Number(idOpcionRespuesta) : null,
          },
          opciones: listaPreguntaOpcionDTO,
        }),
      })
      setShowSuccess(true)
    } catch (err) {
      if (err instanceof ApiError) {
        if (err.codigo === "PREGUNTA_DUPLICADA") {
          setDuplicateMessage(err.message)
        } else if (err.codigo === "PONDERACION_INVALIDA") {
          setShowPonderacionError(true)
        } else if (err.detalles && err.detalles.length > 0) {
          setValidationMessages(err.detalles)
        } else {
          setValidationMessages([err.message])
        }
      } else {
        setValidationMessages([
          "No se pudo conectar con el servidor backend (verifique que esté corriendo en el puerto 8080)",
        ])
      }
    } finally {
      setIsSubmitting(false)
    }
  }

  const handleVolver = () => {
    setSelectedPreguntaId(null)
    setCurrentScreen("cu20-gestionar-preguntas")
  }

  return (
    <div className="p-4 sm:p-6 space-y-5 sm:space-y-6">
      <div>
        <h1 className="text-xl sm:text-2xl font-bold text-foreground">Modificar Pregunta</h1>
        <p className="text-sm sm:text-base text-muted-foreground">
          Modifique los datos de la pregunta y las ponderaciones de sus opciones de respuesta
        </p>
      </div>

      {validationMessages.length > 0 && (
        <Alert variant="destructive">
          <AlertCircle className="h-4 w-4" />
          <AlertDescription>
            <ul className="list-disc pl-4">
              {validationMessages.map((msg, i) => (
                <li key={i}>{msg}</li>
              ))}
            </ul>
          </AlertDescription>
        </Alert>
      )}

      {isLoading ? (
        <Card>
          <CardContent className="py-10 text-center text-muted-foreground">
            Cargando datos de la pregunta...
          </CardContent>
        </Card>
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
          <Card>
            <CardHeader>
              <CardTitle>Datos de la Pregunta</CardTitle>
              <CardDescription>Todos los campos son obligatorios excepto Descripción</CardDescription>
            </CardHeader>
            <CardContent className="space-y-4">
              <div className="space-y-2">
                <Label>Competencia *</Label>
                <Select
                  value={idCompetencia}
                  onValueChange={(v) => {
                    setIdCompetencia(v)
                    setIdFactor("")
                  }}
                >
                  <SelectTrigger className="w-full">
                    <SelectValue placeholder="Seleccione competencia" />
                  </SelectTrigger>
                  <SelectContent>
                    {competencias.map((comp) => (
                      <SelectItem key={comp.id} value={comp.id.toString()}>
                        {comp.nombre}
                      </SelectItem>
                    ))}
                  </SelectContent>
                </Select>
              </div>

              <div className="space-y-2">
                <Label>Factor *</Label>
                <Select value={idFactor} onValueChange={setIdFactor} disabled={!idCompetencia}>
                  <SelectTrigger className="w-full">
                    <SelectValue placeholder="Seleccione factor" />
                  </SelectTrigger>
                  <SelectContent>
                    {factores.map((fac) => (
                      <SelectItem key={fac.id} value={fac.id.toString()}>
                        {fac.nombre}
                      </SelectItem>
                    ))}
                  </SelectContent>
                </Select>
              </div>

              <div className="space-y-2">
                <Label htmlFor="nombre-pregunta">Nombre de Pregunta * (máx. {MAX_LEN_NOMBRE} car.)</Label>
                <Input
                  id="nombre-pregunta"
                  placeholder="Ej: METODOLOGIA VALOR GANADO"
                  value={nombre}
                  onChange={(e) => setNombre(e.target.value.toUpperCase())}
                  className="uppercase"
                />
              </div>

              <div className="space-y-2">
                <Label htmlFor="enunciado">Enunciado (Pregunta) *</Label>
                <Textarea
                  id="enunciado"
                  placeholder="Ingrese el enunciado completo de la pregunta..."
                  value={enunciado}
                  onChange={(e) => setEnunciado(e.target.value.toUpperCase())}
                  className="uppercase min-h-[100px]"
                />
              </div>

              <div className="space-y-2">
                <Label htmlFor="descripcion">Descripción (Opcional)</Label>
                <Textarea
                  id="descripcion"
                  placeholder="Descripción o contexto adicional..."
                  value={descripcion}
                  onChange={(e) => setDescripcion(e.target.value.toUpperCase())}
                  className="uppercase"
                />
              </div>
            </CardContent>
          </Card>

          <Card>
            <CardHeader>
              <CardTitle>Opción de Respuesta y Ponderaciones</CardTitle>
              <CardDescription>
                Seleccione la opción de respuesta y asigne la ponderación a cada ítem (deben sumar 10 puntos)
              </CardDescription>
            </CardHeader>
            <CardContent className="space-y-4">
              <div className="space-y-2">
                <Label>Opción de Respuesta *</Label>
                <Select
                  value={idOpcionRespuesta}
                  onValueChange={(v) => {
                    setIdOpcionRespuesta(v)
                    setPonderaciones({})
                  }}
                >
                  <SelectTrigger className="w-full">
                    <SelectValue placeholder="Seleccione opción de respuesta" />
                  </SelectTrigger>
                  <SelectContent>
                    {opcionesRespuesta.map((opc) => (
                      <SelectItem key={opc.id} value={opc.id.toString()}>
                        {opc.nombre}
                      </SelectItem>
                    ))}
                  </SelectContent>
                </Select>
              </div>

              {selectedOpcionRespuesta && (
                <>
                  <Table>
                    <TableHeader>
                      <TableRow>
                        <TableHead className="w-16">Orden</TableHead>
                        <TableHead>Descripción del Ítem</TableHead>
                        <TableHead className="w-28">Ponderación</TableHead>
                      </TableRow>
                    </TableHeader>
                    <TableBody>
                      {selectedOpcionRespuesta.items.map((item) => (
                        <TableRow key={item.id}>
                          <TableCell className="font-mono text-center">{item.ordenVisualizacion}</TableCell>
                          <TableCell className="whitespace-normal min-w-[140px]">{item.descripcion}</TableCell>
                          <TableCell>
                            <Input
                              type="number"
                              min="0"
                              max="10"
                              step="0.5"
                              placeholder="0"
                              value={ponderaciones[item.id] ?? ""}
                              onChange={(e) => handlePonderacionChange(item.id, e.target.value)}
                              className="w-full min-w-[80px]"
                            />
                          </TableCell>
                        </TableRow>
                      ))}
                    </TableBody>
                  </Table>

                  <div className="flex justify-between items-center p-3 bg-muted rounded-md">
                    <span className="font-medium">Total Ponderaciones:</span>
                    <span
                      className={`font-bold text-lg ${
                        Math.abs(calculateTotalPonderacion() - 10) < 0.001 ? "text-green-600" : "text-destructive"
                      }`}
                    >
                      {calculateTotalPonderacion().toFixed(1)} / 10
                    </span>
                  </div>

                  <p className="text-xs text-muted-foreground">
                    * Las ponderaciones deben sumar exactamente 10 puntos y ser valores mayores o iguales a 0
                  </p>
                </>
              )}
            </CardContent>
          </Card>
        </div>
      )}

      <div className="flex flex-col-reverse sm:flex-row sm:justify-end gap-2">
        <Button variant="outline" className="w-full sm:w-auto" onClick={handleVolver}>
          Cancelar
        </Button>
        <Button className="w-full sm:w-auto" onClick={handleSubmit} disabled={isLoading || isSubmitting || !selectedPreguntaId}>
          {isSubmitting ? "Guardando..." : "Aceptar"}
        </Button>
      </div>

      {/* Dialog de éxito de modificación */}
      <Dialog open={showSuccess} onOpenChange={setShowSuccess}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle className="flex items-center gap-2 text-green-600">
              <CheckCircle2 className="h-5 w-5" />
              Pregunta Modificada
            </DialogTitle>
            <DialogDescription>
              La Pregunta <strong>{nombre}</strong> se ha modificado correctamente.
            </DialogDescription>
          </DialogHeader>
          <DialogFooter>
            <Button
              onClick={() => {
                setShowSuccess(false)
                handleVolver()
              }}
            >
              Aceptar
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      {/* Dialog de pregunta duplicada */}
      <Dialog open={!!duplicateMessage} onOpenChange={() => setDuplicateMessage(null)}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle className="flex items-center gap-2 text-destructive">
              <AlertCircle className="h-5 w-5" />
              Pregunta Duplicada
            </DialogTitle>
            <DialogDescription>{duplicateMessage}</DialogDescription>
          </DialogHeader>
          <DialogFooter>
            <Button onClick={() => setDuplicateMessage(null)}>Aceptar</Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      {/* Dialog de error de ponderación */}
      <Dialog open={showPonderacionError} onOpenChange={setShowPonderacionError}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle className="flex items-center gap-2 text-destructive">
              <AlertCircle className="h-5 w-5" />
              Error de Ponderación
            </DialogTitle>
            <DialogDescription>
              Las ponderaciones deben sumar 10 puntos y ser mayores o iguales a 0. Actualmente suman:{" "}
              {calculateTotalPonderacion().toFixed(1)}
            </DialogDescription>
          </DialogHeader>
          <DialogFooter>
            <Button onClick={() => setShowPonderacionError(false)}>Aceptar</Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  )
}
