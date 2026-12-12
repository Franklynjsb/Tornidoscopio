"use client"

import { useWireframe, type Screen } from "@/lib/wireframe-context"
import {
  Users,
  FileQuestion,
  Award,
  LogOut,
  Home,
  User,
  ListChecks,
  Upload,
  Briefcase,
  Target,
  Layers,
  X,
  PanelLeftClose,
} from "lucide-react"
import { cn } from "@/lib/utils"

const menuItems: { label: string; icon: React.ElementType; screen: Screen; matchScreens?: Screen[] }[] = [
  { label: "Inicio", icon: Home, screen: "dashboard" },
  { label: "Importar candidatos", icon: Upload, screen: "cu06-importar-candidatos" },
  { label: "Alta de puesto", icon: Briefcase, screen: "cu09-alta-puesto" },
  { label: "Alta de competencia", icon: Target, screen: "cu13-alta-competencia" },
  { label: "Alta de factor", icon: Layers, screen: "cu17-alta-factor" },
  {
    label: "Preguntas",
    icon: FileQuestion,
    screen: "cu20-gestionar-preguntas",
    matchScreens: ["cu20-gestionar-preguntas", "cu21-alta-pregunta", "cu22-modificar-pregunta"],
  },
  {
    label: "Opciones de respuestas",
    icon: ListChecks,
    screen: "cu24-gestionar-opciones-respuesta",
    matchScreens: ["cu24-gestionar-opciones-respuesta", "cu29-alta-opcion-respuesta"],
  },
  { label: "Evaluar candidatos", icon: Users, screen: "cu25-evaluar-candidatos" },
  { label: "Orden de mérito", icon: Award, screen: "cu28-orden-merito" },
]

interface SidebarProps {
  isOpen?: boolean
  onClose?: () => void
  desktopOpen?: boolean
  onToggleDesktop?: () => void
}

export function Sidebar({
  isOpen = false,
  onClose,
  desktopOpen = true,
  onToggleDesktop,
}: SidebarProps) {
  const { currentScreen, setCurrentScreen, setUserType, consultorUsuario, setConsultorUsuario } = useWireframe()

  const handleSelectScreen = (screen: Screen) => {
    setCurrentScreen(screen)
    onClose?.()
  }

  const handleLogout = () => {
    setUserType(null)
    setConsultorUsuario(null)
    setCurrentScreen("cu01-autenticar-usuario")
    onClose?.()
  }

  const sidebarContent = (mode: "desktop" | "mobile") => (
    <>
      <div className="flex items-center justify-between gap-1.5 border-b border-sidebar-border px-3 py-4">
        <div className="flex items-center gap-2.5 min-w-0">
          <div className="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-sidebar-primary text-sidebar-primary-foreground font-bold text-xs">
            CH
          </div>
          <div className="min-w-0">
            <h1 className="text-base font-bold leading-tight text-sidebar-primary whitespace-nowrap">Capit@l Humano</h1>
            <p className="text-xs text-sidebar-foreground/70 truncate">Sistema de Evaluaciones</p>
          </div>
        </div>
        {mode === "mobile" ? (
          <button
            type="button"
            onClick={onClose}
            aria-label="Cerrar menú"
            className="shrink-0 rounded-md p-1 text-sidebar-foreground/80 hover:bg-sidebar-accent hover:text-sidebar-accent-foreground"
          >
            <X className="h-5 w-5" />
          </button>
        ) : (
          onToggleDesktop && (
            <button
              type="button"
              onClick={onToggleDesktop}
              aria-label="Ocultar menú"
              title="Ocultar menú"
              className="shrink-0 rounded-md p-1 text-sidebar-foreground/80 hover:bg-sidebar-accent hover:text-sidebar-accent-foreground"
            >
              <PanelLeftClose className="h-5 w-5" />
            </button>
          )
        )}
      </div>

      <nav className="flex-1 space-y-1 overflow-y-auto p-3">
        {menuItems.map((item) => {
          const isActive = item.matchScreens
            ? item.matchScreens.includes(currentScreen)
            : currentScreen === item.screen
          return (
            <button
              key={item.screen}
              onClick={() => handleSelectScreen(item.screen)}
              className={cn(
                "flex w-full items-center gap-3 rounded-md px-3 py-2 text-left text-sm font-medium transition-colors",
                isActive
                  ? "bg-sidebar-primary text-sidebar-primary-foreground"
                  : "text-sidebar-foreground hover:bg-sidebar-accent hover:text-sidebar-accent-foreground"
              )}
            >
              <item.icon className="h-4 w-4 shrink-0" />
              <span className="truncate">{item.label}</span>
            </button>
          )
        })}
      </nav>

      <div className="border-t border-sidebar-border p-3">
        <div className="mb-2 flex items-center gap-3 px-3 py-2">
          <User className="h-4 w-4 shrink-0 text-sidebar-foreground/80" />
          <div className="min-w-0">
            <p className="text-sm font-medium truncate">{consultorUsuario || "Consultor"}</p>
            <p className="text-xs text-sidebar-foreground/70 truncate">Consultor</p>
          </div>
        </div>
        <button
          onClick={handleLogout}
          className="w-full flex items-center gap-3 px-3 py-2.5 rounded-md text-sm font-medium text-destructive hover:bg-destructive/10 transition-colors"
        >
          <LogOut className="h-4 w-4" />
          Cerrar Sesión
        </button>
      </div>
    </>
  )

  return (
    <>
      {/* Sidebar colapsable en pantallas medianas y grandes */}
      {desktopOpen && (
        <aside className="hidden md:flex h-dvh w-64 shrink-0 flex-col border-r border-sidebar-border bg-sidebar text-sidebar-foreground">
          {sidebarContent("desktop")}
        </aside>
      )}

      {/* Menú deslizable (drawer) en celulares */}
      {isOpen && (
        <div className="fixed inset-0 z-50 flex md:hidden">
          <div
            className="fixed inset-0 bg-black/50"
            onClick={onClose}
            aria-hidden="true"
          />
          <aside className="relative z-10 flex h-dvh w-72 max-w-[85vw] flex-col border-r border-sidebar-border bg-sidebar text-sidebar-foreground shadow-xl pt-[env(safe-area-inset-top)] pb-[env(safe-area-inset-bottom)]">
            {sidebarContent("mobile")}
          </aside>
        </div>
      )}
    </>
  )
}
