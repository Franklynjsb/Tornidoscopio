"use client"

import { useState } from "react"
import { useWireframe } from "@/lib/wireframe-context"
import { apiFetch, ApiError } from "@/lib/api"
import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { Label } from "@/components/ui/label"
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card"
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs"
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select"
import { AlertCircle, User, ClipboardList, Eye, EyeOff } from "lucide-react"
import { Alert, AlertDescription } from "@/components/ui/alert"

// Alineado con enum TipoDocumento en DiagramaDeClases.puml
export type TipoDocumento = "DNI" | "LC" | "LE" | "PP"

export function AutenticarUsuarioScreen() {
  const { setCurrentScreen, setUserType, setConsultorUsuario, setClaveIngresoCandidato } = useWireframe()
  const [activeTab, setActiveTab] = useState("consultor")

  // GestorAutenticacion.loginConsultor(u: String, p: String): Boolean
  const [usuario, setUsuario] = useState("")
  const [password, setPassword] = useState("")
  const [showPassword, setShowPassword] = useState(false)

  // GestorAutenticacion.loginCandidato(t: TipoDocumento, d: String, c: String): Boolean
  const [tipoDocumento, setTipoDocumento] = useState<TipoDocumento | "">("")
  const [nroDocumento, setNroDocumento] = useState("")
  const [claveIngreso, setClaveIngreso] = useState("")

  const [errorMessage, setErrorMessage] = useState<string | null>(null)
  const [isLoading, setIsLoading] = useState(false)

  const handleConsultorLogin = async () => {
    setErrorMessage(null)
    if (!usuario.trim() || !password.trim()) {
      setErrorMessage("Debe ingresar su usuario y contraseña")
      return
    }
    setIsLoading(true)
    try {
      const response = await apiFetch<{ autenticado: boolean }>("/auth/consultor", {
        method: "POST",
        body: JSON.stringify({
          usuario: usuario.trim(),
          password,
        }),
      })
      if (response?.autenticado) {
        setConsultorUsuario(usuario.trim().toUpperCase())
        setUserType("consultor")
        setCurrentScreen("dashboard")
      } else {
        setErrorMessage("El usuario o la contraseña no son válidos")
      }
    } catch (err) {
      setErrorMessage(
        err instanceof ApiError
          ? err.message
          : "No se pudo conectar con el servidor de autenticación"
      )
    } finally {
      setIsLoading(false)
    }
  }

  const handleCandidatoLogin = async () => {
    setErrorMessage(null)
    if (!tipoDocumento || !nroDocumento.trim() || !claveIngreso.trim()) {
      setErrorMessage("Debe ingresar tipo de documento, número de documento y clave de ingreso")
      return
    }
    const claveNormalizada = claveIngreso.trim().toUpperCase()
    setIsLoading(true)
    try {
      const response = await apiFetch<{ autenticado: boolean }>("/auth/candidato", {
        method: "POST",
        body: JSON.stringify({
          tipoDocumento,
          nroDocumento: nroDocumento.trim(),
          claveIngreso: claveNormalizada,
        }),
      })
      if (response?.autenticado) {
        setClaveIngresoCandidato(claveNormalizada)
        setUserType("candidato")
        setCurrentScreen("cu26-completar-cuestionario")
      } else {
        setErrorMessage(
          "Los datos ingresados no son válidos o no existe un cuestionario para el Candidato"
        )
      }
    } catch (err) {
      setErrorMessage(
        err instanceof ApiError
          ? err.message
          : "No se pudo conectar con el servidor de autenticación"
      )
    } finally {
      setIsLoading(false)
    }
  }

  return (
    <div className="min-h-dvh flex items-center justify-center bg-gradient-to-br from-muted to-background p-3 sm:p-4 pt-[max(1rem,env(safe-area-inset-top))] pb-[max(1rem,env(safe-area-inset-bottom))]">
      <Card className="w-full max-w-md">
        <CardHeader className="text-center space-y-2">
          <div className="mx-auto w-14 h-14 sm:w-16 sm:h-16 bg-primary rounded-xl flex items-center justify-center mb-1 sm:mb-2">
            <span className="text-xl sm:text-2xl font-bold text-primary-foreground">CH</span>
          </div>
          <CardTitle className="text-xl sm:text-2xl">Capit@l Humano</CardTitle>
          <CardDescription>
            Sistema de Gestión de Evaluaciones de Perfiles
          </CardDescription>
        </CardHeader>
        <CardContent>
          <Tabs
            value={activeTab}
            onValueChange={(v) => {
              setActiveTab(v)
              setErrorMessage(null)
            }}
            className="w-full"
          >
            <TabsList className="grid w-full grid-cols-2 h-auto mb-5 sm:mb-6">
              <TabsTrigger
                value="consultor"
                className="flex items-center justify-center gap-1.5 py-2 px-2 text-xs sm:text-sm whitespace-normal text-center leading-tight min-h-10"
              >
                <User className="h-4 w-4 shrink-0" aria-hidden="true" />
                <span>Usuario Consultor</span>
              </TabsTrigger>
              <TabsTrigger
                value="candidato"
                className="flex items-center justify-center gap-1.5 py-2 px-2 text-xs sm:text-sm whitespace-normal text-center leading-tight min-h-10"
              >
                <ClipboardList className="h-4 w-4 shrink-0" aria-hidden="true" />
                <span>Realizar Cuestionario</span>
              </TabsTrigger>
            </TabsList>

            <TabsContent value="consultor" className="space-y-4">
              <form
                onSubmit={(e) => {
                  e.preventDefault()
                  handleConsultorLogin()
                }}
                className="space-y-4"
              >
                <div className="space-y-2">
                  <Label htmlFor="usuario">Usuario *</Label>
                  <Input
                    id="usuario"
                    placeholder="Ingrese su usuario"
                    value={usuario}
                    onChange={(e) => setUsuario(e.target.value.toUpperCase())}
                    maxLength={15}
                    className="uppercase"
                  />
                  <p className="text-xs text-muted-foreground">Máximo 15 caracteres</p>
                </div>
                <div className="space-y-2">
                  <Label htmlFor="password">Contraseña *</Label>
                  <div className="relative">
                    <Input
                      id="password"
                      type={showPassword ? "text" : "password"}
                      placeholder="********"
                      value={password}
                      onChange={(e) => setPassword(e.target.value)}
                      maxLength={20}
                      autoComplete="current-password"
                      className="pr-11"
                    />
                    <button
                      type="button"
                      onClick={() => setShowPassword((prev) => !prev)}
                      aria-label={showPassword ? "Ocultar contraseña" : "Mostrar contraseña"}
                      aria-pressed={showPassword}
                      title={showPassword ? "Ocultar contraseña" : "Mostrar contraseña"}
                      className="absolute inset-y-0 right-0 flex w-10 items-center justify-center rounded-r-md text-muted-foreground hover:text-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring/50"
                    >
                      {showPassword ? (
                        <EyeOff className="h-4 w-4" aria-hidden="true" />
                      ) : (
                        <Eye className="h-4 w-4" aria-hidden="true" />
                      )}
                    </button>
                  </div>
                  <p className="text-xs text-muted-foreground">Máximo 20 caracteres</p>
                </div>

                {errorMessage && (
                  <Alert variant="destructive">
                    <AlertCircle className="h-4 w-4" />
                    <AlertDescription>{errorMessage}</AlertDescription>
                  </Alert>
                )}

                <div className="flex gap-2 pt-2">
                  <Button type="submit" className="w-full" disabled={isLoading}>
                    {isLoading ? "Validando..." : "Ingresar como Consultor"}
                  </Button>
                </div>
              </form>
            </TabsContent>

            <TabsContent value="candidato" className="space-y-4">
              <form
                onSubmit={(e) => {
                  e.preventDefault()
                  handleCandidatoLogin()
                }}
                className="space-y-4"
              >
                <div className="space-y-2">
                  <Label htmlFor="tipo-doc">Tipo de Documento *</Label>
                  <Select value={tipoDocumento} onValueChange={(v) => setTipoDocumento(v as TipoDocumento)}>
                    <SelectTrigger id="tipo-doc">
                      <SelectValue placeholder="Seleccione tipo" />
                    </SelectTrigger>
                    <SelectContent>
                      <SelectItem value="DNI">DNI</SelectItem>
                      <SelectItem value="LE">LE</SelectItem>
                      <SelectItem value="LC">LC</SelectItem>
                      <SelectItem value="PP">PP (Pasaporte)</SelectItem>
                    </SelectContent>
                  </Select>
                </div>
                <div className="space-y-2">
                  <Label htmlFor="nro-doc">Número de Documento *</Label>
                  <Input
                    id="nro-doc"
                    placeholder="Ej: 40123456"
                    value={nroDocumento}
                    onChange={(e) => setNroDocumento(e.target.value)}
                  />
                </div>
                <div className="space-y-2">
                  <Label htmlFor="clave">Clave de Ingreso *</Label>
                  <Input
                    id="clave"
                    placeholder="Ej: A1B2C3D4"
                    value={claveIngreso}
                    onChange={(e) => setClaveIngreso(e.target.value.toUpperCase())}
                    maxLength={8}
                    className="uppercase font-mono"
                  />
                  <p className="text-xs text-muted-foreground">
                    Ingrese la clave de 8 caracteres asignada para su evaluación
                  </p>
                </div>

                {errorMessage && (
                  <Alert variant="destructive">
                    <AlertCircle className="h-4 w-4" />
                    <AlertDescription>{errorMessage}</AlertDescription>
                  </Alert>
                )}

                <div className="flex gap-2 pt-2">
                  <Button type="submit" className="w-full" disabled={isLoading}>
                    {isLoading ? "Validando..." : "Ingresar al Cuestionario"}
                  </Button>
                </div>
              </form>
            </TabsContent>
          </Tabs>
        </CardContent>
      </Card>
    </div>
  )
}
