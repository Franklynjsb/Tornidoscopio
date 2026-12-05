import { jsPDF } from "jspdf"
import autoTable from "jspdf-autotable"

export interface PuestoPdfInfo {
  codigo: string
  nombre: string
  nombreEmpresa: string
}

export interface CandidatoOrdenMeritoPdf {
  nombreCandidato: string
  apellidoCandidato: string
  tipoDocumento: string
  nroDocumento: string
  puntajeTotalObtenido: number | null
  estadoCuestionario: string
  fechaInicio: string | null
  fechaFinOUltimoIngreso: string | null
  cantAccesos: number
  cumpleMinimos?: boolean
}

export interface OrdenMeritoPdfParams {
  puesto: PuestoPdfInfo
  fechaEvaluacionLabel: string
  listado: CandidatoOrdenMeritoPdf[]
}

type JsPDFWithAutoTable = jsPDF & {
  lastAutoTable?: {
    finalY: number
  }
}

function formatearFecha(iso: string | null): string {
  if (!iso) return "-"
  return iso.replace("T", " ").substring(0, 19)
}

function formatearFechaEmision(date: Date): string {
  const pad = (n: number) => String(n).padStart(2, "0")
  return `${pad(date.getDate())}/${pad(date.getMonth() + 1)}/${date.getFullYear()} ${pad(
    date.getHours()
  )}:${pad(date.getMinutes())}`
}

export function generarOrdenMeritoPdf({
  puesto,
  fechaEvaluacionLabel,
  listado,
}: OrdenMeritoPdfParams): void {
  const doc = new jsPDF({
    orientation: "landscape",
    unit: "mm",
    format: "a4",
  }) as JsPDFWithAutoTable

  const pageWidth = doc.internal.pageSize.getWidth()
  const pageHeight = doc.internal.pageSize.getHeight()
  const marginX = 14
  const contentWidth = pageWidth - marginX * 2

  const cumplenMinimos = listado.filter(
    (d) => d.estadoCuestionario === "COMPLETO" && d.cumpleMinimos
  )
  const noCumplenMinimos = listado.filter(
    (d) => d.estadoCuestionario === "COMPLETO" && !d.cumpleMinimos
  )
  const incompletos = listado.filter((d) => d.estadoCuestionario === "INCOMPLETO")
  const sinContestarYOtros = listado.filter(
    (d) =>
      d.estadoCuestionario === "SIN_CONTESTAR" ||
      d.estadoCuestionario === "ACTIVO" ||
      d.estadoCuestionario === "EN_PROCESO"
  )

  // --- Encabezado institucional ---
  doc.setFillColor(30, 58, 138) // azul oscuro institucional
  doc.rect(0, 0, pageWidth, 24, "F")

  doc.setTextColor(255, 255, 255)
  doc.setFont("helvetica", "bold")
  doc.setFontSize(16)
  doc.text("Capit@l Humano", marginX, 11)

  doc.setFont("helvetica", "normal")
  doc.setFontSize(9.5)
  doc.text("Sistema de Gestión de Evaluaciones de Perfiles", marginX, 17.5)

  doc.setFont("helvetica", "bold")
  doc.setFontSize(14)
  doc.text("ORDEN DE MÉRITO", pageWidth - marginX, 11, { align: "right" })

  doc.setFont("helvetica", "normal")
  doc.setFontSize(9)
  doc.text(
    `Emitido: ${formatearFechaEmision(new Date())}`,
    pageWidth - marginX,
    17.5,
    { align: "right" }
  )

  // --- Bloque de metadatos del puesto ---
  let currentY = 30
  doc.setFillColor(241, 245, 249)
  doc.setDrawColor(203, 213, 225)
  doc.roundedRect(marginX, currentY, contentWidth, 18, 2, 2, "FD")

  doc.setTextColor(15, 23, 42)
  doc.setFont("helvetica", "bold")
  doc.setFontSize(9.5)
  doc.text("Puesto:", marginX + 4, currentY + 6.5)
  doc.setFont("helvetica", "normal")
  doc.text(`${puesto.codigo} - ${puesto.nombre}`, marginX + 20, currentY + 6.5)

  doc.setFont("helvetica", "bold")
  doc.text("Empresa:", marginX + 4, currentY + 13)
  doc.setFont("helvetica", "normal")
  doc.text(puesto.nombreEmpresa || "-", marginX + 22, currentY + 13)

  const rightColX = pageWidth / 2 + 10
  doc.setFont("helvetica", "bold")
  doc.text("Evaluación:", rightColX, currentY + 6.5)
  doc.setFont("helvetica", "normal")
  doc.text(fechaEvaluacionLabel, rightColX + 24, currentY + 6.5)

  doc.setFont("helvetica", "bold")
  doc.text("Total candidatos:", rightColX, currentY + 13)
  doc.setFont("helvetica", "normal")
  doc.text(String(listado.length), rightColX + 33, currentY + 13)

  currentY += 25

  // Helper para renderizar cada sección con control de salto de página
  const renderSection = (
    titulo: string,
    headerColor: [number, number, number],
    columns: string[],
    rows: (string | number)[][],
    emptyMessage: string,
    columnStyles?: Record<number, { halign?: "left" | "center" | "right"; cellWidth?: number }>
  ) => {
    if (currentY > pageHeight - 38) {
      doc.addPage()
      currentY = 18
    }

    doc.setTextColor(headerColor[0], headerColor[1], headerColor[2])
    doc.setFont("helvetica", "bold")
    doc.setFontSize(10.5)
    doc.text(titulo, marginX, currentY)
    currentY += 3

    const bodyRows =
      rows.length > 0
        ? rows
        : [[{ content: emptyMessage, colSpan: columns.length, styles: { halign: "center" as const, textColor: [100, 116, 139] as [number, number, number], fontStyle: "italic" as const } }]]

    autoTable(doc, {
      startY: currentY,
      head: [columns],
      body: bodyRows,
      theme: "grid",
      showHead: "everyPage",
      margin: { left: marginX, right: marginX, bottom: 16 },
      styles: {
        font: "helvetica",
        fontSize: 8.5,
        cellPadding: 2.5,
        textColor: [30, 41, 59],
        lineColor: [226, 232, 240],
        lineWidth: 0.2,
        overflow: "linebreak",
      },
      headStyles: {
        fillColor: headerColor,
        textColor: [255, 255, 255],
        fontStyle: "bold",
        fontSize: 8.5,
      },
      alternateRowStyles: {
        fillColor: [248, 250, 252],
      },
      columnStyles,
    })

    currentY = (doc.lastAutoTable?.finalY ?? currentY + 12) + 8
  }

  // 1. Cumplen mínimos
  renderSection(
    `1. Candidatos con Cuestionario COMPLETO que Cumplen Puntajes Mínimos (${cumplenMinimos.length})`,
    [22, 163, 74],
    ["Orden", "Tipo Doc", "Nro Doc", "Apellido", "Nombre", "Puntaje Total", "Fecha Inicio", "Fecha Fin", "Accesos"],
    cumplenMinimos.map((dto, index) => [
      index + 1,
      dto.tipoDocumento,
      dto.nroDocumento,
      dto.apellidoCandidato,
      dto.nombreCandidato,
      dto.puntajeTotalObtenido != null ? dto.puntajeTotalObtenido.toFixed(2) : "-",
      formatearFecha(dto.fechaInicio),
      formatearFecha(dto.fechaFinOUltimoIngreso),
      dto.cantAccesos,
    ]),
    "Ningún candidato en esta categoría",
    {
      0: { halign: "center", cellWidth: 16 },
      1: { halign: "center", cellWidth: 20 },
      5: { halign: "right", cellWidth: 26 },
      8: { halign: "center", cellWidth: 18 },
    }
  )

  // 2. No alcanzan mínimos
  renderSection(
    `2. Candidatos con Cuestionario COMPLETO que No Alcanzan Puntajes Mínimos (${noCumplenMinimos.length})`,
    [217, 119, 6],
    ["Tipo Doc", "Nro Doc", "Apellido", "Nombre", "Puntaje Total", "Fecha Inicio", "Fecha Fin", "Accesos"],
    noCumplenMinimos.map((dto) => [
      dto.tipoDocumento,
      dto.nroDocumento,
      dto.apellidoCandidato,
      dto.nombreCandidato,
      dto.puntajeTotalObtenido != null ? dto.puntajeTotalObtenido.toFixed(2) : "-",
      formatearFecha(dto.fechaInicio),
      formatearFecha(dto.fechaFinOUltimoIngreso),
      dto.cantAccesos,
    ]),
    "Ningún candidato en esta categoría",
    {
      0: { halign: "center", cellWidth: 20 },
      4: { halign: "right", cellWidth: 26 },
      7: { halign: "center", cellWidth: 18 },
    }
  )

  // 3. Incompletos
  renderSection(
    `3. Cuestionarios en Estado INCOMPLETO (${incompletos.length})`,
    [71, 85, 105],
    ["Tipo Doc", "Nro Doc", "Apellido", "Nombre", "Estado", "Fecha Inicio", "Último Ingreso", "Accesos"],
    incompletos.map((dto) => [
      dto.tipoDocumento,
      dto.nroDocumento,
      dto.apellidoCandidato,
      dto.nombreCandidato,
      dto.estadoCuestionario,
      formatearFecha(dto.fechaInicio),
      formatearFecha(dto.fechaFinOUltimoIngreso),
      dto.cantAccesos,
    ]),
    "Ningún candidato en esta categoría",
    {
      0: { halign: "center", cellWidth: 20 },
      4: { halign: "center", cellWidth: 28 },
      7: { halign: "center", cellWidth: 18 },
    }
  )

  // 4. Sin contestar / otros
  renderSection(
    `4. Cuestionarios en Estado SIN_CONTESTAR / Otros (${sinContestarYOtros.length})`,
    [220, 38, 38],
    ["Tipo Doc", "Nro Doc", "Apellido", "Nombre", "Estado", "Accesos"],
    sinContestarYOtros.map((dto) => [
      dto.tipoDocumento,
      dto.nroDocumento,
      dto.apellidoCandidato,
      dto.nombreCandidato,
      dto.estadoCuestionario,
      dto.cantAccesos,
    ]),
    "Ningún candidato en esta categoría",
    {
      0: { halign: "center", cellWidth: 22 },
      4: { halign: "center", cellWidth: 34 },
      5: { halign: "center", cellWidth: 22 },
    }
  )

  // --- Pie de página con numeración en todas las hojas ---
  const totalPages = doc.getNumberOfPages()
  for (let i = 1; i <= totalPages; i++) {
    doc.setPage(i)
    doc.setDrawColor(203, 213, 225)
    doc.line(marginX, pageHeight - 11, pageWidth - marginX, pageHeight - 11)
    doc.setFont("helvetica", "normal")
    doc.setFontSize(8)
    doc.setTextColor(100, 116, 139)
    doc.text(
      `Capit@l Humano — Orden de Mérito (${puesto.codigo})`,
      marginX,
      pageHeight - 6.5
    )
    doc.text(
      `Página ${i} de ${totalPages}`,
      pageWidth - marginX,
      pageHeight - 6.5,
      { align: "right" }
    )
  }

  const codigoLimpio = (puesto.codigo || "puesto").replace(/[^a-zA-Z0-9_-]/g, "_")
  const filename = `orden-merito-${codigoLimpio}.pdf`

  doc.autoPrint()
  const blobUrl = doc.output("bloburl")
  const opened = window.open(blobUrl, "_blank")
  if (!opened) {
    doc.save(filename)
  }
}
