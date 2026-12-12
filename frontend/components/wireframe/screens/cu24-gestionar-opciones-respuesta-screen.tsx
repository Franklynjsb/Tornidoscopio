"use client"

import { useEffect, useState } from "react"
import { useWireframe } from "@/lib/wireframe-context"
import { apiFetch, ApiError } from "@/lib/api"
import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { Label } from "@/components/ui/label"
import { Badge } from "@/components/ui/badge"
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card"
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table"
import { Alert, AlertDescription } from "@/components/ui/alert"
import { Search, Plus, Pencil, Trash2, AlertCircle } from "lucide-react"

// Alineado con OpcionRespuestaDTO e ItemOpcionDTO en DiagramaDeClases.puml y CU024
export interface ItemOpcionDTO {
  id: number
  ordenVisualizacion: number
  descripcion: string
}

export interface OpcionRespuestaDTO {
  id: number
  nombre: string
  descripcion: string
  items: ItemOpcionDTO[]
}

export function GestionarOpcionesRespuestaScreen() {
  const { setCurrentScreen, refreshOpcionesRespuesta, setRefreshOpcionesRespuesta } = useWireframe()
  const [opciones, setOpciones] = useState<OpcionRespuestaDTO[]>([])
  const [searchNombre, setSearchNombre] = useState("")
  const [hasSearched, setHasSearched] = useState(false)
  const [isLoading, setIsLoading] = useState(false)
  const [errorMessage, setErrorMessage] = useState<string | null>(null)
  const [selectedOpcion, setSelectedOpcion] = useState<OpcionRespuestaDTO | null>(null)

  // CU024 Paso 3 y 4: buscar opciones de respuesta (criterio "contiene"; vacío retorna todas)
  const ejecutarBusqueda = async (criterio: string) => {
    setErrorMessage(null)
    setIsLoading(true)
    try {
      const params = new URLSearchParams()
      if (criterio.trim()) {
        params.set("criterios", criterio.trim())
      }
      const query = params.toString()
      const resultado = await apiFetch<OpcionRespuestaDTO[]>(
        `/opciones-respuesta${query ? `?${query}` : ""}`
      )
      setOpciones(resultado)
      setHasSearched(true)
      setSelectedOpcion(null)
    } catch (err) {
      if (err instanceof ApiError) {
        setErrorMessage(err.message)
      } else {
        setErrorMessage("No se pudo conectar con el servidor backend (verifique que esté corriendo en el puerto 8080)")
      }
      setHasSearched(false)
    } finally {
      setIsLoading(false)
    }
  }

  // Flujo Alternativo 3.A.2: al retornar de CU029, actualiza la grilla automáticamente
  useEffect(() => {
    if (refreshOpcionesRespuesta) {
      setRefreshOpcionesRespuesta(false)
      ejecutarBusqueda(searchNombre)
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [refreshOpcionesRespuesta])

  return (
    <div className="p-4 sm:p-6 space-y-5 sm:space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div className="min-w-0">
          <h1 className="text-xl sm:text-2xl font-bold text-foreground">Gestionar Opciones de Respuestas</h1>
          <p className="text-sm sm:text-base text-muted-foreground">
            Busque opciones de respuesta por nombre para crear nuevas, modificar o dar de baja
          </p>
        </div>
        {/* Flujo Alternativo 3.A: Invoca CU029 - Dar de alta Opción de Respuesta */}
        <Button className="w-full sm:w-auto shrink-0" onClick={() => setCurrentScreen("cu29-alta-opcion-respuesta")}>
          <Plus className="h-4 w-4 mr-2" aria-hidden="true" />
          Nuevo
        </Button>
      </div>

      {errorMessage && (
        <Alert variant="destructive">
          <AlertCircle className="h-4 w-4" />
          <AlertDescription>{errorMessage}</AlertDescription>
        </Alert>
      )}

      {/* Pasos 2 y 3: Pantalla en blanco con criterio de búsqueda Nombre */}
      <Card>
        <CardHeader>
          <CardTitle>Criterios de Búsqueda</CardTitle>
          <CardDescription>
            Ingrese el nombre de la opción de respuesta (criterio &ldquo;contiene&rdquo;). Si presiona Buscar sin
            ingresar datos, se retornarán todas las opciones existentes.
          </CardDescription>
        </CardHeader>
        <CardContent>
          <form
            onSubmit={(e) => {
              e.preventDefault()
              ejecutarBusqueda(searchNombre)
            }}
          >
            <div className="max-w-md space-y-2">
              <Label htmlFor="nombre-opcion">Nombre de la opción de respuesta</Label>
              <Input
                id="nombre-opcion"
                placeholder="Ej: VERDADERO / FALSO (o vacío para ver todas)..."
                value={searchNombre}
                onChange={(e) => setSearchNombre(e.target.value.toUpperCase())}
                className="uppercase"
              />
            </div>
            <div className="flex flex-wrap gap-2 mt-4">
              <Button type="submit" disabled={isLoading}>
                <Search className="h-4 w-4 mr-2" aria-hidden="true" />
                {isLoading ? "Buscando..." : "Buscar"}
              </Button>
              <Button
                type="button"
                variant="outline"
                onClick={() => {
                  setSearchNombre("")
                  setOpciones([])
                  setHasSearched(false)
                  setErrorMessage(null)
                  setSelectedOpcion(null)
                }}
              >
                Limpiar
              </Button>
            </div>
          </form>
        </CardContent>
      </Card>

      {/* Paso 4 y 5: Lista de opciones coincidentes */}
      {hasSearched && (
        <Card>
          <CardHeader>
            <CardTitle>Resultados de Búsqueda</CardTitle>
            <CardDescription>{opciones.length} opción(es) de respuesta encontrada(s)</CardDescription>
          </CardHeader>
          <CardContent>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead className="w-12">Sel.</TableHead>
                  <TableHead>Nombre</TableHead>
                  <TableHead>Descripción</TableHead>
                  <TableHead>Lista de Opciones</TableHead>
                  <TableHead className="text-right">Acciones</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {opciones.map((opcion) => (
                  <TableRow
                    key={opcion.id}
                    className={selectedOpcion?.id === opcion.id ? "bg-muted" : ""}
                    onClick={() => setSelectedOpcion(opcion)}
                  >
                    <TableCell>
                      <input
                        type="radio"
                        name="opcion-respuesta"
                        checked={selectedOpcion?.id === opcion.id}
                        onChange={() => setSelectedOpcion(opcion)}
                        className="h-4 w-4"
                      />
                    </TableCell>
                    <TableCell className="font-medium text-sm whitespace-normal min-w-[140px]">{opcion.nombre}</TableCell>
                    <TableCell className="text-sm text-muted-foreground whitespace-normal min-w-[180px] max-w-md">
                      {opcion.descripcion}
                    </TableCell>
                    <TableCell className="whitespace-normal min-w-[200px]">
                      <div className="flex flex-wrap gap-1">
                        {(opcion.items || []).map((item) => (
                          <Badge key={item.id ?? item.ordenVisualizacion} variant="secondary" className="text-xs font-normal whitespace-normal text-left">
                            {item.ordenVisualizacion}. {item.descripcion}
                          </Badge>
                        ))}
                      </div>
                    </TableCell>
                    <TableCell className="text-right">
                      <div className="flex justify-end gap-2">
                        <Button
                          size="sm"
                          variant="outline"
                          title="CU030 - Modificar Opción de Respuesta (Próxima Entrega)"
                          disabled
                        >
                          <Pencil className="h-4 w-4" />
                        </Button>
                        <Button
                          size="sm"
                          variant="outline"
                          title="CU031 - Dar de Baja Opción de Respuesta (Próxima Entrega)"
                          className="text-destructive hover:bg-destructive/10"
                          disabled
                        >
                          <Trash2 className="h-4 w-4" />
                        </Button>
                      </div>
                    </TableCell>
                  </TableRow>
                ))}
                {opciones.length === 0 && (
                  <TableRow>
                    <TableCell colSpan={5} className="text-center text-muted-foreground py-8">
                      No se encontraron opciones de respuesta con los criterios ingresados
                    </TableCell>
                  </TableRow>
                )}
              </TableBody>
            </Table>
          </CardContent>
        </Card>
      )}

      {/* Observaciones: En cualquier flujo el actor puede presionar Salir sin guardar */}
      <div className="flex justify-end">
        <Button variant="outline" className="w-full sm:w-auto" onClick={() => setCurrentScreen("dashboard")}>
          Salir
        </Button>
      </div>
    </div>
  )
}
