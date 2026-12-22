/**
 * Google Apps Script — Sincronización de Fichas de Caso a Google Drive
 * Fundación Vuelo Controlado
 *
 * INSTRUCCIONES DE INSTALACIÓN:
 * 1. Creá una carpeta raíz en tu Google Drive (ej. "Vuelo Controlado - Casos").
 * 2. Copiá el ID de esa carpeta desde la URL:
 *    https://drive.google.com/drive/folders/<ESTE_ES_EL_ID>
 * 3. Pegalo abajo en ROOT_FOLDER_ID.
 * 4. En https://script.google.com creá un proyecto nuevo, pegá este código y guardá.
 * 5. Hacé clic en "Implementar" -> "Nueva implementación" -> tipo "Aplicación web":
 *    - Ejecutar como: "Yo" (tu cuenta dueña de la carpeta)
 *    - Quién tiene acceso: "Cualquier persona"
 * 6. Autorizá los permisos de Drive, Docs y Sheets cuando te los pida.
 * 7. Copiá la URL de la aplicación web (termina en /exec) y pegala en la app:
 *    Ajustes -> Sincronización Google Drive.
 */

const ROOT_FOLDER_ID = 'PEGAR_AQUI_EL_ID_DE_TU_CARPETA_RAIZ';

function doPost(e) {
  try {
    const payload = JSON.parse(e.postData.contents);
    const eventName = (payload.eventName || 'Evento').toString().trim();
    const eventDate = (payload.eventDate || '').toString().trim();
    const cases = Array.isArray(payload.cases) ? payload.cases : [];

    if (!ROOT_FOLDER_ID || ROOT_FOLDER_ID === 'PEGAR_AQUI_EL_ID_DE_TU_CARPETA_RAIZ') {
      return jsonResponse({
        success: false,
        message: 'Falta configurar ROOT_FOLDER_ID en el Google Apps Script.',
      });
    }

    if (cases.length === 0) {
      return jsonResponse({
        success: false,
        message: 'No se recibieron fichas de casos para sincronizar.',
      });
    }

    const rootFolder = DriveApp.getFolderById(ROOT_FOLDER_ID);
    const folderName = sanitizeFileName(
      eventDate ? `${eventName} (${eventDate})` : eventName
    );
    const eventFolder = getOrCreateSubfolder(rootFolder, folderName);

    // 1. Crear o actualizar un Google Doc individual por cada ficha de caso
    let processedCount = 0;
    for (let i = 0; i < cases.length; i++) {
      const c = cases[i];
      if (!c || !c.id) continue;
      upsertCaseDocument(eventFolder, c);
      processedCount++;
    }

    // 2. Actualizar la planilla consolidada del evento en Google Sheets
    upsertEventSpreadsheet(eventFolder, folderName, cases);

    return jsonResponse({
      success: true,
      syncedCount: processedCount,
      folderName: folderName,
      folderUrl: eventFolder.getUrl(),
      message: `${processedCount} ficha(s) guardada(s) en la carpeta "${folderName}" de Google Drive.`,
    });
  } catch (err) {
    return jsonResponse({
      success: false,
      message: 'Error en Apps Script: ' + err.toString(),
    });
  }
}

function doGet() {
  return jsonResponse({
    ok: true,
    service: 'Vuelo Controlado - Drive Sync',
  });
}

function getOrCreateSubfolder(parentFolder, name) {
  const existing = parentFolder.getFoldersByName(name);
  if (existing.hasNext()) {
    return existing.next();
  }
  return parentFolder.createFolder(name);
}

function findFileByCaseId(folder, caseId) {
  const files = folder.getFiles();
  while (files.hasNext()) {
    const file = files.next();
    if (file.getDescription() === caseId) {
      return file;
    }
  }
  return null;
}

function upsertCaseDocument(folder, c) {
  const caseId = c.id.toString();
  const shortId = caseId.substring(0, 8);
  const timeLabel = formatTime(c.timestamp);
  const docTitle = sanitizeFileName(
    `Ficha ${timeLabel} - ${c.gender || 'N/E'} (${c.ageRange || 'N/E'}) [${shortId}]`
  );

  let file = findFileByCaseId(folder, caseId);
  let doc;
  if (file) {
    file.setName(docTitle);
    doc = DocumentApp.openById(file.getId());
  } else {
    doc = DocumentApp.create(docTitle);
    file = DriveApp.getFileById(doc.getId());
    file.setDescription(caseId);
    file.moveTo(folder);
  }

  const body = doc.getBody();
  body.clear();

  body.appendParagraph('FICHA DE ATENCIÓN — VUELO CONTROLADO')
    .setHeading(DocumentApp.ParagraphHeading.HEADING1);
  body.appendParagraph(`Evento: ${c.eventName || ''}`);
  body.appendParagraph(`Fecha y hora: ${c.timestamp || ''}`);
  body.appendParagraph(`ID Caso: ${caseId}`);
  body.appendParagraph(`Registrado por: ${c.registeredByUserName || ''}`);

  body.appendParagraph('1. Perfil y Contexto')
    .setHeading(DocumentApp.ParagraphHeading.HEADING2);
  body.appendParagraph(`Género: ${c.gender || 'No especifica'}`);
  body.appendParagraph(`Rango etario: ${c.ageRange || ''}`);
  body.appendParagraph(`Momento del evento: ${c.moment || ''}`);
  body.appendParagraph(`Duración de la atención: ${c.duration || ''}`);
  const arrival = c.accompaniedBy
    ? `${c.arrivalMode || ''} (${c.accompaniedBy})`
    : (c.arrivalMode || '');
  body.appendParagraph(`¿Cómo llega?: ${arrival}`);

  body.appendParagraph('2. Consumo de Sustancias')
    .setHeading(DocumentApp.ParagraphHeading.HEADING2);
  body.appendParagraph(`¿Consumió algo?: ${c.consumedSubstances || ''}`);
  const entries = c.substanceEntries || {};
  const subList = Object.keys(entries).map((k) =>
    entries[k] ? `${k} (${entries[k]})` : k
  );
  body.appendParagraph(`Sustancias: ${subList.length ? subList.join(', ') : 'Ninguna registrada'}`);
  if (c.mdmaPillName) {
    body.appendParagraph(`Pastilla MDMA: ${c.mdmaPillName}`);
  }
  if (c.otherSubstanceName) {
    body.appendParagraph(`Otra sustancia: ${c.otherSubstanceName}`);
  }
  body.appendParagraph(`¿Primera vez consumiendo?: ${c.isFirstTimeConsuming || ''}`);
  body.appendParagraph(`Enfermedad de base: ${c.underlyingCondition || ''}`);

  body.appendParagraph('3. Signos y Síntomas')
    .setHeading(DocumentApp.ParagraphHeading.HEADING2);
  const phys = Array.isArray(c.physicalSymptoms) ? c.physicalSymptoms.slice() : [];
  if (c.otherPhysicalSymptoms) phys.push(`Otro: ${c.otherPhysicalSymptoms}`);
  body.appendParagraph(`Signos físicos: ${phys.length ? phys.join(', ') : 'Ninguno'}`);
  const psych = Array.isArray(c.psychologicalSymptoms) ? c.psychologicalSymptoms : [];
  body.appendParagraph(`Signos psicológicos / emocionales: ${psych.length ? psych.join(', ') : 'Ninguno'}`);

  body.appendParagraph('4. Intervención y Resolución')
    .setHeading(DocumentApp.ParagraphHeading.HEADING2);
  body.appendParagraph(`Intervino equipo de salud: ${c.healthTeamIntervened ? 'Sí' : 'No'}`);
  body.appendParagraph(`Caso complejo: ${c.isComplexCase ? 'Sí' : 'No'}`);
  const resolution = c.otherResolution
    ? `${c.resolution || ''} (${c.otherResolution})`
    : (c.resolution || '');
  body.appendParagraph(`Resolución: ${resolution}`);
  body.appendParagraph(`Vuelo que atendió: ${c.attendingStaff || ''}`);
  body.appendParagraph(`Información relevante: ${c.relevantInfo || 'Sin observaciones adicionales'}`);

  doc.saveAndClose();
}

function upsertEventSpreadsheet(folder, folderName, cases) {
  const sheetTitle = sanitizeFileName(`Planilla Casos - ${folderName}`);
  const existing = folder.getFilesByName(sheetTitle);
  let ss;
  if (existing.hasNext()) {
    ss = SpreadsheetApp.openById(existing.next().getId());
  } else {
    ss = SpreadsheetApp.create(sheetTitle);
    const file = DriveApp.getFileById(ss.getId());
    file.moveTo(folder);
  }

  const sheet = ss.getSheets()[0];
  const headers = [
    'ID Caso',
    'Fecha y Hora',
    'Evento',
    'Género',
    'Rango Edad',
    'Momento',
    'Duración',
    '¿Cómo llega?',
    '¿Consumió algo?',
    'Sustancias y Cantidad',
    '¿Primera vez?',
    'Enfermedad de Base',
    'Signos Físicos',
    'Signos Emocionales / Conductuales',
    'Intervino Salud',
    'Caso Complejo',
    'Resolución del Caso',
    'Vuelo que Atendió',
    'Info Relevante',
  ];

  // Leer filas existentes por ID Caso para no perder casos sincronizados desde otros dispositivos
  const rowMap = {};
  const lastRow = sheet.getLastRow();
  if (lastRow > 1) {
    const existingValues = sheet.getRange(2, 1, lastRow - 1, headers.length).getValues();
    for (let r = 0; r < existingValues.length; r++) {
      const id = existingValues[r][0];
      if (id) rowMap[id.toString()] = existingValues[r];
    }
  }

  for (let i = 0; i < cases.length; i++) {
    const c = cases[i];
    if (!c || !c.id) continue;
    const entries = c.substanceEntries || {};
    let subsText = Object.keys(entries)
      .map((k) => (entries[k] ? `${k} (${entries[k]})` : k))
      .join('; ');
    if (c.mdmaPillName) subsText += ` [Pastilla: ${c.mdmaPillName}]`;

    const phys = Array.isArray(c.physicalSymptoms) ? c.physicalSymptoms.slice() : [];
    if (c.otherPhysicalSymptoms) phys.push(c.otherPhysicalSymptoms);

    const psych = Array.isArray(c.psychologicalSymptoms) ? c.psychologicalSymptoms : [];

    rowMap[c.id.toString()] = [
      c.id,
      c.timestamp || '',
      c.eventName || '',
      c.gender || '',
      c.ageRange || '',
      c.moment || '',
      c.duration || '',
      c.accompaniedBy ? `${c.arrivalMode || ''}: ${c.accompaniedBy}` : (c.arrivalMode || ''),
      c.consumedSubstances || '',
      subsText,
      c.isFirstTimeConsuming || '',
      c.underlyingCondition || '',
      phys.join('; '),
      psych.join('; '),
      c.healthTeamIntervened ? 'Si' : 'No',
      c.isComplexCase ? 'Si' : 'No',
      c.otherResolution ? `${c.resolution || ''}: ${c.otherResolution}` : (c.resolution || ''),
      c.attendingStaff || '',
      c.relevantInfo || '',
    ];
  }

  const allRows = [headers];
  const ids = Object.keys(rowMap);
  for (let i = 0; i < ids.length; i++) {
    allRows.push(rowMap[ids[i]]);
  }

  sheet.clearContents();
  sheet.getRange(1, 1, allRows.length, headers.length).setValues(allRows);
  sheet.setFrozenRows(1);
}

function formatTime(isoString) {
  if (!isoString) return '00-00';
  try {
    const d = new Date(isoString);
    const hh = String(d.getHours()).padStart(2, '0');
    const mm = String(d.getMinutes()).padStart(2, '0');
    return `${hh}-${mm}`;
  } catch (_) {
    return '00-00';
  }
}

function sanitizeFileName(name) {
  return name.replace(/[\\/:*?"<>|]/g, '-').trim();
}

function jsonResponse(obj) {
  return ContentService.createTextOutput(JSON.stringify(obj))
    .setMimeType(ContentService.MimeType.JSON);
}
