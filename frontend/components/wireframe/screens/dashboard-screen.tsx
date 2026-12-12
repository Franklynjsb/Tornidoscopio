"use client"

import { useEffect, useState } from "react"
import { useWireframe, type Screen } from "@/lib/wireframe-context"
import { apiFetch } from "@/lib/api"
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card"
import {
  Building2,
  FileQuestion,
  Users,
  ClipboardCheck,
  Award,
  PlusCircle,
  ListChecks,
  Upload,
  Briefcase,
  Target,
  Layers,
} from "lucide-react"

interface PuestoResumen {
  id: number
  cantCandidatos?: number
  cantEvaluacionesCompletas?: number
}

interface CompetenciaResumen {
  id: number
  nombre: string
}

interface PreguntaResumen {
  id: number
}

interface DashboardStats {
  puestosActivos: number | null
  preguntasRegistradas: number | null
  candidatosEnEvaluacion: number | null
  cuestionariosCompletos: number | null
}

const quickActions: { label: string; screen: Screen; icon: React.ElementType }[] = [
  { label: "Importar Candidatos", screen: "cu06-importar-candidatos", icon: Upload },
  { label: "Dar de Alta Puesto", screen: "cu09-alta-puesto", icon: Briefcase },
  { label: "Dar de Alta Competencia", screen: "cu13-alta-competencia", icon: Target },
  { label: "Dar de Alta Factor", screen: "cu17-alta-factor", icon: Layers },
  { label: "Gestionar Preguntas", screen: "cu20-gestionar-preguntas", icon: FileQuestion },
  { label: "Dar de Alta Pregunta", screen: "cu21-alta-pregunta", icon: PlusCircle },
  { label: "Gestionar Opciones de Respuestas", screen: "cu24-gestionar-opciones-respuesta", icon: ListChecks },
  { label: "Dar de Alta Opción de Respuesta", screen: "cu29-alta-opcion-respuesta", icon: PlusCircle },
  { label: "Evaluar Candidatos", screen: "cu25-evaluar-candidatos", icon: Users },
  { label: "Emitir Orden de Mérito", screen: "cu28-orden-merito", icon: Award },
]

export function DashboardScreen() {
  const { setCurrentScreen } = useWireframe()
  const [loadingStats, setLoadingStats] = useState(true)
  const [counts, setCounts] = useState<DashboardStats>({
    puestosActivos: null,
    preguntasRegistradas: null,
    candidatosEnEvaluacion: null,
    cuestionariosCompletos: null,
  })

  useEffect(() => {
    let active = true
    const loadStats = async () => {
      setLoadingStats(true)
      try {
        // Usa el endpoint dedicado GET /api/dashboard/resumen (4 COUNT(*) en una sola llamada)
        const resumen = await apiFetch<DashboardStats>("/dashboard/resumen")
        if (!active) return
        setCounts({
          puestosActivos: resumen.puestosActivos ?? 0,
          preguntasRegistradas: resumen.preguntasRegistradas ?? 0,
          candidatosEnEvaluacion: resumen.candidatosEnEvaluacion ?? 0,
          cuestionariosCompletos: resumen.cuestionariosCompletos ?? 0,
        })
      } catch {
        // Fallback si el backend aún no fue reiniciado con DashboardController
        try {
          const [puestos, competencias] = await Promise.all([
            apiFetch<PuestoResumen[]>("/puestos"),
            apiFetch<CompetenciaResumen[]>("/competencias"),
          ])
          const listasPreguntas = await Promise.all(
            (competencias || []).map((c) =>
              apiFetch<PreguntaResumen[]>(
                `/preguntas?competencia=${encodeURIComponent(c.nombre)}`
              ).catch(() => [] as PreguntaResumen[])
            )
          )
          const preguntasUnicas = new Set<number>()
          for (const lista of listasPreguntas) {
            for (const p of lista) {
              preguntasUnicas.add(p.id)
            }
          }
          const listaPuestos = puestos || []
          if (!active) return
          setCounts({
            puestosActivos: listaPuestos.length,
            preguntasRegistradas: preguntasUnicas.size,
            candidatosEnEvaluacion: listaPuestos.reduce(
              (acc, p) => acc + (p.cantCandidatos ?? 0),
              0
            ),
            cuestionariosCompletos: listaPuestos.reduce(
              (acc, p) => acc + (p.cantEvaluacionesCompletas ?? 0),
              0
            ),
          })
        } catch {
          if (!active) return
          setCounts({
            puestosActivos: null,
            preguntasRegistradas: null,
            candidatosEnEvaluacion: null,
            cuestionariosCompletos: null,
          })
        }
      } finally {
        if (active) setLoadingStats(false)
      }
    }

    loadStats()
    return () => {
      active = false
    }
  }, [])

  const formatStat = (value: number | null) => {
    if (loadingStats) return "..."
    return value === null ? "—" : String(value)
  }

  const stats = [
    {
      label: "Puestos Activos",
      value: formatStat(counts.puestosActivos),
      icon: Building2,
      color: "text-primary",
    },
    {
      label: "Preguntas Registradas",
      value: formatStat(counts.preguntasRegistradas),
      icon: FileQuestion,
      color: "text-accent",
    },
    {
      label: "Candidatos en Evaluación",
      value: formatStat(counts.candidatosEnEvaluacion),
      icon: Users,
      color: "text-chart-3",
    },
    {
      label: "Cuestionarios Completos",
      value: formatStat(counts.cuestionariosCompletos),
      icon: ClipboardCheck,
      color: "text-chart-4",
    },
  ]

  return (
    <div className="p-4 sm:p-6 space-y-5 sm:space-y-6">
      <div>
        <h1 className="text-xl sm:text-2xl font-bold text-foreground">Panel Principal</h1>
        <p className="text-sm sm:text-base text-muted-foreground">
          Bienvenido al Sistema de Gestión de Evaluaciones de Perfiles (Capit@l Humano)
        </p>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3 sm:gap-4">
        {stats.map((stat) => (
          <Card key={stat.label}>
            <CardContent className="pt-2 sm:pt-4">
              <div className="flex items-center gap-3 sm:gap-4">
                <div className={`p-2.5 sm:p-3 rounded-lg bg-muted shrink-0 ${stat.color}`}>
                  <stat.icon className="h-5 w-5 sm:h-6 sm:w-6" aria-hidden="true" />
                </div>
                <div className="min-w-0">
                  <p className="text-xl sm:text-2xl font-bold">{stat.value}</p>
                  <p className="text-xs sm:text-sm text-muted-foreground">{stat.label}</p>
                </div>
              </div>
            </CardContent>
          </Card>
        ))}
      </div>

      <Card>
        <CardHeader>
          <CardTitle>Accesos Rápidos</CardTitle>
          <CardDescription>Acceda directamente a cada una de las funcionalidades del sistema</CardDescription>
        </CardHeader>
        <CardContent>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 sm:gap-4">
            {quickActions.map((action) => (
              <button
                key={action.screen}
                onClick={() => setCurrentScreen(action.screen)}
                className="flex items-center gap-3 sm:gap-4 p-3.5 sm:p-4 rounded-lg border border-border hover:bg-muted transition-colors text-left min-w-0"
              >
                <div className="p-2 rounded-md bg-primary/10 text-primary shrink-0">
                  <action.icon className="h-5 w-5" aria-hidden="true" />
                </div>
                <span className="font-medium text-sm">{action.label}</span>
              </button>
            ))}
          </div>
        </CardContent>
      </Card>
    </div>
  )
}
