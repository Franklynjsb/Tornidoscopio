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
import { Alert, AlertDescription } from "@/components/ui/alert"
import { AlertCircle, CheckCircle2, Plus, Trash2 } from "lucide-react"

interface ItemRow {
  rowKey: number
  ordenVisualizacion: string
  descripcion: string
}

const MAX_LEN_NOMBRE = 150
const MAX_LEN_DESCRIPCION_ITEM = 255

function crearFilasIniciales(): ItemRow[] {
  return [
    { rowKey: 1, ordenVisualizacion: "1", descripcion: "" },
    { rowKey: 2, ordenVisualizacion: "2", descripcion: "" },
  ]
}

export function AltaOpcionRespuestaScreen() {
  const { setCurrentScreen, setRefreshOpcionesRespuesta } = useWireframe()

  const [nombre, setNombre] = useState("")
  const [descripcion, setDescripcion] = useState("")
  const [items, setItems] = useState<ItemRow[]>(crearFilasIniciales)
  const [nextRowKey, setNextRowKey] = useState(3)

  const [isSubmitting, setIsSubmitting] = useState(false)
  const [validationMessages, setValidationMessages] = useState<string[]>([])
  const [businessError, setBusinessError] = useState<{ title: string; message: string } | null>(null)
  const [createdNombre, setCreatedNombre] = useState("")
  const [showSuccess, setShowSuccess] = useState(false)

  const handleAddItem = () => {
    const maxOrden = items.reduce((max, item) => {
      const parsed = parseInt(item.ordenVisualizacion, 10)
      return !isNaN(parsed) && parsed > max ? parsed : max
    }, 0)
    const nextOrden = maxOrden > 0 ? maxOrden + 1 : items.length + 1
    setItems((prev) => [
      ...prev,
      { rowKey: nextRowKey, ordenVisualizacion: String(nextOrden), descripcion: "" },
    ])
    setNextRowKey((k) => k + 1)
  }

  const handleRemoveItem = (rowKey: number) => {
    setItems((prev) => prev.filter((item) => item.rowKey !== rowKey))
  }

  const handleItemChange = (rowKey: number, field: "ordenVisualizacion" | "descripcion", value: string) => {
    setItems((prev) =>
      prev.map((item) =>
        item.rowKey === rowKey
          ? { ...item, [field]: field === "descripcion" ? value.toUpperCase() : value }
          : item
      )
    )
  }

  // CU029 Paso 2 y Flujos Alternativos 2.A, 2.B, 2.C, 2.D
  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault()
    setValidationMessages([])
    setBusinessError(null)

    const itemsPayload = items.map((item) => {
      const ordenTrim = item.ordenVisualizacion.trim()
      const ordenNum = ordenTrim === "" ? null : Number(ordenTrim)
      return {
        ordenVisualizacion: ordenNum !== null && Number.isInteger(ordenNum) ? ordenNum : null,
        descripcion: item.descripcion.trim(),
      }
    })

    setIsSubmitting(true)
    try {
      await apiFetch("/opciones-respuesta", {
        method: "POST",
        body: JSON.stringify({
          nombre: nombre.trim(),
          descripcion: descripcion.trim(),
          items: itemsPayload,
        }),
      })
      setCreatedNombre(nombre.trim().toUpperCase())
      setShowSuccess(true)
    } catch (err) {
      if (err instanceof ApiError) {
        if (err.codigo === "OPCION_DUPLICADA") {
          setBusinessError({ title: "Nombre Ya Existente", message: err.message })
        } else if (err.codigo === "ORDEN_NO_CONSECUTIVO") {
          setBusinessError({ title: "Orden de Visualización Inválido", message: err.message })
        } else if (err.codigo === "DESCRIPCION_REPETIDA") {
          setBusinessError({ title: "Descripción de Opción Repetida", message: err.message })
        } else if (err.detalles && err.detalles.length > 0) {
          // Flujo Alternativo 2.A: muestra TODAS las omisiones sin tapar campos ni botones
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

  // Pasos 4, 5 y 5.A: "¿Desea cargar otra?" -> SI vuelve al paso 1 limpiando campos; NO termina y vuelve a CU024
  const handleSuccessResponse = (continueAdding: boolean) => {
    setShowSuccess(false)
    if (continueAdding) {
      setNombre("")
      setDescripcion("")
      setItems(crearFilasIniciales())
      setNextRowKey(3)
      setValidationMessages([])
      setBusinessError(null)
    } else {
      setRefreshOpcionesRespuesta(true)
      setCurrentScreen("cu24-gestionar-opciones-respuesta")
    }
  }

  return (
    <div className="p-4 sm:p-6 space-y-5 sm:space-y-6">
      <div>
        <h1 className="text-xl sm:text-2xl font-bold text-foreground">Dar de Alta Opción de Respuesta</h1>
        <p className="text-sm sm:text-base text-muted-foreground">
          Complete el nombre, la descripción y la lista de opciones con orden de visualización consecutivo
        </p>
      </div>

      {/* Flujo Alternativo 2.A: lista de TODAS las omisiones sin tapar campos ni botones */}
      {validationMessages.length > 0 && (
        <Alert variant="destructive">
          <AlertCircle className="h-4 w-4" />
          <AlertDescription>
            <ul className="list-disc pl-4 space-y-1">
              {validationMessages.map((msg, i) => (
                <li key={i}>{msg}</li>
              ))}
            </ul>
          </AlertDescription>
        </Alert>
      )}

      <form onSubmit={handleSubmit} className="space-y-6">
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
          {/* Datos generales */}
          <Card>
            <CardHeader>
              <CardTitle>Datos de la Opción de Respuesta</CardTitle>
              <CardDescription>Todos los campos son obligatorios (ingreso automático en mayúsculas)</CardDescription>
            </CardHeader>
            <CardContent className="space-y-4">
              <div className="space-y-2">
                <Label htmlFor="nombre-opcion-alta">Nombre * (máx. {MAX_LEN_NOMBRE} car.)</Label>
                <Input
                  id="nombre-opcion-alta"
                  placeholder="Ej: ESCALA LIKERT 5 NIVELES"
                  value={nombre}
                  onChange={(e) => setNombre(e.target.value.toUpperCase())}
                  maxLength={MAX_LEN_NOMBRE}
                  className="uppercase"
                />
              </div>

              <div className="space-y-2">
                <Label htmlFor="descripcion-opcion-alta">Descripción *</Label>
                <Textarea
                  id="descripcion-opcion-alta"
                  placeholder="Ej: ESCALA DE VALORACIÓN DE 5 OPCIONES DESDE MALO HASTA EXCELENTE"
                  value={descripcion}
                  onChange={(e) => setDescripcion(e.target.value.toUpperCase())}
                  className="uppercase min-h-[120px]"
                />
              </div>
            </CardContent>
          </Card>

          {/* Lista de Opciones (ItemOpcion: orden de visualización + descripción) */}
          <Card>
            <CardHeader className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between space-y-0">
              <div className="min-w-0">
                <CardTitle>Lista de Opciones</CardTitle>
                <CardDescription>
                  Agregue al menos 2 opciones con orden consecutivo desde 1 y descripciones únicas
                </CardDescription>
              </div>
              <Button type="button" variant="outline" size="sm" className="w-full sm:w-auto shrink-0" onClick={handleAddItem}>
                <Plus className="h-4 w-4 mr-1" aria-hidden="true" />
                Agregar
              </Button>
            </CardHeader>
            <CardContent className="space-y-4">
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead className="w-24">Orden *</TableHead>
                    <TableHead>Descripción *</TableHead>
                    <TableHead className="w-16 text-right">Quitar</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {items.map((item) => (
                    <TableRow key={item.rowKey}>
                      <TableCell>
                        <Input
                          type="number"
                          min="1"
                          step="1"
                          value={item.ordenVisualizacion}
                          onChange={(e) => handleItemChange(item.rowKey, "ordenVisualizacion", e.target.value)}
                          className="font-mono text-center min-w-[64px]"
                        />
                      </TableCell>
                      <TableCell>
                        <Input
                          placeholder="Ej: BUENO"
                          value={item.descripcion}
                          onChange={(e) => handleItemChange(item.rowKey, "descripcion", e.target.value)}
                          maxLength={MAX_LEN_DESCRIPCION_ITEM}
                          className="uppercase min-w-[160px]"
                        />
                      </TableCell>
                      <TableCell className="text-right">
                        <Button
                          type="button"
                          size="sm"
                          variant="ghost"
                          className="text-destructive hover:bg-destructive/10"
                          onClick={() => handleRemoveItem(item.rowKey)}
                          title="Quitar opción"
                          aria-label="Quitar opción"
                        >
                          <Trash2 className="h-4 w-4" aria-hidden="true" />
                        </Button>
                      </TableCell>
                    </TableRow>
                  ))}
                  {items.length === 0 && (
                    <TableRow>
                      <TableCell colSpan={3} className="text-center text-muted-foreground py-6">
                        No hay opciones cargadas. Presione &ldquo;Agregar&rdquo; para añadir ítems.
                      </TableCell>
                    </TableRow>
                  )}
                </TableBody>
              </Table>
              <p className="text-xs text-muted-foreground">
                * El orden de visualización debe ser consecutivo comenzando en 1 (1, 2, 3...) y no se permiten
                descripciones repetidas.
              </p>
            </CardContent>
          </Card>
        </div>

        <div className="flex flex-col-reverse sm:flex-row sm:justify-end gap-2">
          <Button
            type="button"
            variant="outline"
            className="w-full sm:w-auto"
            onClick={() => setCurrentScreen("cu24-gestionar-opciones-respuesta")}
          >
            Cancelar
          </Button>
          <Button type="submit" className="w-full sm:w-auto" disabled={isSubmitting}>
            {isSubmitting ? "Guardando..." : "Aceptar"}
          </Button>
        </div>
      </form>

      {/* Pasos 3 y 4: Mensaje de éxito con botones SI y NO */}
      <Dialog open={showSuccess} onOpenChange={setShowSuccess}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle className="flex items-center gap-2 text-green-600">
              <CheckCircle2 className="h-5 w-5" />
              Opción de Respuesta Creada
            </DialogTitle>
            <DialogDescription>
              La opción <strong>{createdNombre}</strong> se ha creado correctamente. ¿Desea cargar otra?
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

      {/* Flujos Alternativos 2.B (Nombre duplicado), 2.C (Orden no consecutivo), 2.D (Descripción repetida) */}
      <Dialog open={!!businessError} onOpenChange={() => setBusinessError(null)}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle className="flex items-center gap-2 text-destructive">
              <AlertCircle className="h-5 w-5" />
              {businessError?.title}
            </DialogTitle>
            <DialogDescription>{businessError?.message}</DialogDescription>
          </DialogHeader>
          <DialogFooter>
            <Button onClick={() => setBusinessError(null)}>Aceptar</Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  )
}
