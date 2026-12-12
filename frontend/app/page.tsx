"use client"

import { useState } from "react"
import { Menu } from "lucide-react"
import { WireframeProvider, useWireframe } from "@/lib/wireframe-context"
import { Sidebar } from "@/components/wireframe/sidebar"
import { DashboardScreen } from "@/components/wireframe/screens/dashboard-screen"
import { AutenticarUsuarioScreen } from "@/components/wireframe/screens/cu01-autenticar-usuario-screen"
import { ImportarCandidatosScreen } from "@/components/wireframe/screens/cu06-importar-candidatos-screen"
import { AltaPuestoScreen } from "@/components/wireframe/screens/cu09-alta-puesto-screen"
import { AltaCompetenciaScreen } from "@/components/wireframe/screens/cu13-alta-competencia-screen"
import { AltaFactorScreen } from "@/components/wireframe/screens/cu17-alta-factor-screen"
import { GestionarPreguntasScreen } from "@/components/wireframe/screens/cu20-gestionar-preguntas-screen"
import { AltaPreguntaScreen } from "@/components/wireframe/screens/cu21-alta-pregunta-screen"
import { ModificarPreguntaScreen } from "@/components/wireframe/screens/cu22-modificar-pregunta-screen"
import { GestionarOpcionesRespuestaScreen } from "@/components/wireframe/screens/cu24-gestionar-opciones-respuesta-screen"
import { AltaOpcionRespuestaScreen } from "@/components/wireframe/screens/cu29-alta-opcion-respuesta-screen"
import { EvaluarCandidatosScreen } from "@/components/wireframe/screens/cu25-evaluar-candidatos-screen"
import { CompletarCuestionarioScreen } from "@/components/wireframe/screens/cu26-completar-cuestionario-screen"
import { OrdenMeritoScreen } from "@/components/wireframe/screens/cu28-orden-merito-screen"

function WireframeContent() {
  const { currentScreen, userType } = useWireframe()
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false)
  const [desktopMenuOpen, setDesktopMenuOpen] = useState(true)

  // CU01 - Autenticar Usuario
  if (currentScreen === "cu01-autenticar-usuario") {
    return <AutenticarUsuarioScreen />
  }

  // Actor Candidato -> CU26 - Completar Cuestionario (sin sidebar)
  if (userType === "candidato" || currentScreen === "cu26-completar-cuestionario") {
    return <CompletarCuestionarioScreen />
  }

  // Actor Consultor -> Flujo con sidebar
  const renderScreen = () => {
    switch (currentScreen) {
      case "dashboard":
        return <DashboardScreen />
      case "cu06-importar-candidatos":
        return <ImportarCandidatosScreen />
      case "cu09-alta-puesto":
        return <AltaPuestoScreen />
      case "cu13-alta-competencia":
        return <AltaCompetenciaScreen />
      case "cu17-alta-factor":
        return <AltaFactorScreen />
      case "cu20-gestionar-preguntas":
        return <GestionarPreguntasScreen />
      case "cu21-alta-pregunta":
        return <AltaPreguntaScreen />
      case "cu22-modificar-pregunta":
        return <ModificarPreguntaScreen />
      case "cu24-gestionar-opciones-respuesta":
        return <GestionarOpcionesRespuestaScreen />
      case "cu29-alta-opcion-respuesta":
        return <AltaOpcionRespuestaScreen />
      case "cu25-evaluar-candidatos":
        return <EvaluarCandidatosScreen />
      case "cu28-orden-merito":
        return <OrdenMeritoScreen />
      default:
        return <DashboardScreen />
    }
  }

  return (
    <div className="flex h-dvh flex-col md:flex-row overflow-hidden">
      {/* Barra superior en celulares (botón hamburguesa a la izquierda, alineado con el menú) */}
      <header className="flex shrink-0 md:hidden items-center gap-3 border-b border-sidebar-border bg-sidebar px-3 pb-3 pt-[max(0.75rem,env(safe-area-inset-top))] text-sidebar-foreground">
        <button
          type="button"
          onClick={() => setMobileMenuOpen(true)}
          aria-label="Abrir menú"
          className="inline-flex min-h-11 min-w-11 items-center justify-center rounded-md p-2 text-sidebar-foreground hover:bg-sidebar-accent hover:text-sidebar-accent-foreground"
        >
          <Menu className="h-5 w-5" aria-hidden="true" />
        </button>
        <div className="flex items-center gap-2.5 min-w-0">
          <div className="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-sidebar-primary text-sidebar-primary-foreground font-bold text-xs">
            CH
          </div>
          <span className="font-bold text-base text-sidebar-primary truncate">Capit@l Humano</span>
        </div>
      </header>

      <Sidebar
        isOpen={mobileMenuOpen}
        onClose={() => setMobileMenuOpen(false)}
        desktopOpen={desktopMenuOpen}
        onToggleDesktop={() => setDesktopMenuOpen((prev) => !prev)}
      />

      <main className="flex-1 min-w-0 overflow-y-auto overflow-x-hidden bg-background pb-[env(safe-area-inset-bottom)]">
        {/* Botón hamburguesa en escritorio cuando el menú lateral está oculto */}
        {!desktopMenuOpen && (
          <div className="hidden md:flex items-center gap-2 border-b border-border bg-background px-4 py-2 sticky top-0 z-20">
            <button
              type="button"
              onClick={() => setDesktopMenuOpen(true)}
              aria-label="Mostrar menú"
              title="Mostrar menú"
              className="inline-flex items-center gap-2 rounded-md border border-border px-2.5 py-1.5 text-sm font-medium text-foreground hover:bg-muted transition-colors"
            >
              <Menu className="h-4 w-4" />
              Menú
            </button>
          </div>
        )}
        {renderScreen()}
      </main>
    </div>
  )
}

export default function Home() {
  return (
    <WireframeProvider>
      <WireframeContent />
    </WireframeProvider>
  )
}
