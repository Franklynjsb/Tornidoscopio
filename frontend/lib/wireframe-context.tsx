"use client"

import { createContext, useContext, useEffect, useState, type ReactNode } from "react"

export type Screen =
  | "cu01-autenticar-usuario"
  | "dashboard"
  | "cu06-importar-candidatos"
  | "cu09-alta-puesto"
  | "cu13-alta-competencia"
  | "cu17-alta-factor"
  | "cu20-gestionar-preguntas"
  | "cu21-alta-pregunta"
  | "cu22-modificar-pregunta"
  | "cu24-gestionar-opciones-respuesta"
  | "cu29-alta-opcion-respuesta"
  | "cu25-evaluar-candidatos"
  | "cu26-completar-cuestionario"
  | "cu28-orden-merito"

interface WireframeContextType {
  currentScreen: Screen
  setCurrentScreen: (screen: Screen) => void
  userType: "consultor" | "candidato" | null
  setUserType: (type: "consultor" | "candidato" | null) => void
  consultorUsuario: string | null
  setConsultorUsuario: (usuario: string | null) => void
  selectedPreguntaId: number | null
  setSelectedPreguntaId: (id: number | null) => void
  claveIngresoCandidato: string | null
  setClaveIngresoCandidato: (clave: string | null) => void
  refreshOpcionesRespuesta: boolean
  setRefreshOpcionesRespuesta: (refresh: boolean) => void
}

const SESSION_STORAGE_KEY = "capital_humano_session"

interface PersistedSession {
  currentScreen: Screen
  userType: "consultor" | "candidato" | null
  consultorUsuario: string | null
  claveIngresoCandidato: string | null
}

const WireframeContext = createContext<WireframeContextType | undefined>(undefined)

export function WireframeProvider({ children }: { children: ReactNode }) {
  const [currentScreen, setCurrentScreen] = useState<Screen>("cu01-autenticar-usuario")
  const [userType, setUserType] = useState<"consultor" | "candidato" | null>(null)
  const [consultorUsuario, setConsultorUsuario] = useState<string | null>(null)
  const [selectedPreguntaId, setSelectedPreguntaId] = useState<number | null>(null)
  const [claveIngresoCandidato, setClaveIngresoCandidato] = useState<string | null>(null)
  const [refreshOpcionesRespuesta, setRefreshOpcionesRespuesta] = useState(false)
  const [hydrated, setHydrated] = useState(false)

  useEffect(() => {
    try {
      const raw = window.sessionStorage.getItem(SESSION_STORAGE_KEY)
      if (raw) {
        const saved = JSON.parse(raw) as Partial<PersistedSession>
        if (saved.userType === "consultor") {
          setUserType("consultor")
          setConsultorUsuario(saved.consultorUsuario ?? null)
          // Evitar restaurar pantallas que dependen de un ID seleccionado en memoria
          const screenToRestore =
            saved.currentScreen && saved.currentScreen !== "cu22-modificar-pregunta"
              ? saved.currentScreen
              : "dashboard"
          setCurrentScreen(screenToRestore)
        } else if (saved.userType === "candidato" && saved.claveIngresoCandidato) {
          setUserType("candidato")
          setClaveIngresoCandidato(saved.claveIngresoCandidato)
          setCurrentScreen("cu26-completar-cuestionario")
        }
      }
    } catch {
      // Ignorar errores de lectura de sessionStorage
    } finally {
      setHydrated(true)
    }
  }, [])

  useEffect(() => {
    if (!hydrated) return
    try {
      if (!userType) {
        window.sessionStorage.removeItem(SESSION_STORAGE_KEY)
      } else {
        const payload: PersistedSession = {
          currentScreen,
          userType,
          consultorUsuario,
          claveIngresoCandidato,
        }
        window.sessionStorage.setItem(SESSION_STORAGE_KEY, JSON.stringify(payload))
      }
    } catch {
      // Ignorar errores de escritura de sessionStorage
    }
  }, [hydrated, currentScreen, userType, consultorUsuario, claveIngresoCandidato])

  return (
    <WireframeContext.Provider
      value={{
        currentScreen,
        setCurrentScreen,
        userType,
        setUserType,
        consultorUsuario,
        setConsultorUsuario,
        selectedPreguntaId,
        setSelectedPreguntaId,
        claveIngresoCandidato,
        setClaveIngresoCandidato,
        refreshOpcionesRespuesta,
        setRefreshOpcionesRespuesta,
      }}
    >
      {children}
    </WireframeContext.Provider>
  )
}

export function useWireframe() {
  const context = useContext(WireframeContext)
  if (context === undefined) {
    throw new Error("useWireframe must be used within a WireframeProvider")
  }
  return context
}
