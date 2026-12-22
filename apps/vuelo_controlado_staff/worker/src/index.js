/**
 * Cloudflare Worker (Plan Gratuito - Costo $0)
 * Relay seguro para enviar notificaciones Push FCM HTTP v1 cuando se crea
 * una alerta de ayuda urgente en Firestore (`help_alerts/{alertId}`).
 *
 * Secret requerido:
 *   wrangler secret put FIREBASE_SERVICE_ACCOUNT
 *   (pegar el contenido del JSON de la cuenta de servicio de Firebase)
 */

const GOOGLE_TOKEN_URL = 'https://oauth2.googleapis.com/token';
const FIRESTORE_SCOPE = 'https://www.googleapis.com/auth/datastore https://www.googleapis.com/auth/firebase.messaging';

function base64UrlEncode(input) {
  const bytes = typeof input === 'string'
    ? new TextEncoder().encode(input)
    : new Uint8Array(input);
  let binary = '';
  for (let i = 0; i < bytes.length; i++) {
    binary += String.fromCharCode(bytes[i]);
  }
  return btoa(binary).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
}

function pemToArrayBuffer(pem) {
  const clean = pem
    .replace(/-----BEGIN PRIVATE KEY-----/, '')
    .replace(/-----END PRIVATE KEY-----/, '')
    .replace(/\s+/g, '');
  const binary = atob(clean);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) {
    bytes[i] = binary.charCodeAt(i);
  }
  return bytes.buffer;
}

async function getGoogleAccessToken(serviceAccount) {
  const now = Math.floor(Date.now() / 1000);
  const header = base64UrlEncode(JSON.stringify({ alg: 'RS256', typ: 'JWT' }));
  const claim = base64UrlEncode(JSON.stringify({
    iss: serviceAccount.client_email,
    scope: FIRESTORE_SCOPE,
    aud: GOOGLE_TOKEN_URL,
    iat: now,
    exp: now + 3600,
  }));

  const signingInput = `${header}.${claim}`;
  const key = await crypto.subtle.importKey(
    'pkcs8',
    pemToArrayBuffer(serviceAccount.private_key),
    { name: 'RSASSA-PKCS1-v1_5', hash: 'SHA-256' },
    false,
    ['sign'],
  );

  const signature = await crypto.subtle.sign(
    'RSASSA-PKCS1-v1_5',
    key,
    new TextEncoder().encode(signingInput),
  );

  const jwt = `${signingInput}.${base64UrlEncode(signature)}`;
  const res = await fetch(GOOGLE_TOKEN_URL, {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body: new URLSearchParams({
      grant_type: 'urn:ietf:params:oauth:grant-type:jwt-bearer',
      assertion: jwt,
    }),
  });

  if (!res.ok) {
    throw new Error(`OAuth token error: ${res.status} ${await res.text()}`);
  }
  const json = await res.json();
  return json.access_token;
}

function extractString(field) {
  return field?.stringValue ?? null;
}

function extractStringArray(field) {
  const values = field?.arrayValue?.values;
  if (!Array.isArray(values)) return [];
  return values.map((v) => v.stringValue).filter(Boolean);
}

async function fetchFirestoreDoc(projectId, accessToken, path) {
  const url = `https://firestore.googleapis.com/v1/projects/${projectId}/databases/(default)/documents/${path}`;
  const res = await fetch(url, {
    headers: { Authorization: `Bearer ${accessToken}` },
  });
  if (res.status === 404) return null;
  if (!res.ok) {
    throw new Error(`Firestore GET ${path} failed: ${res.status}`);
  }
  return res.json();
}

async function sendFcmNotification(projectId, accessToken, token, title, body, data) {
  const url = `https://fcm.googleapis.com/v1/projects/${projectId}/messages:send`;
  const res = await fetch(url, {
    method: 'POST',
    headers: {
      Authorization: `Bearer ${accessToken}`,
      'Content-Type': 'application/json',
    },
    body: JSON.stringify({
      message: {
        token,
        notification: { title, body },
        data,
        android: {
          priority: 'HIGH',
          notification: {
            channel_id: 'help_alerts_channel',
            sound: 'default',
            default_vibrate_timings: true,
          },
        },
        apns: {
          headers: { 'apns-priority': '10' },
          payload: {
            aps: {
              sound: 'default',
              'content-available': 1,
            },
          },
        },
      },
    }),
  });

  return { ok: res.ok, status: res.status };
}

export default {
  async fetch(request, env) {
    const corsHeaders = {
      'Access-Control-Allow-Origin': '*',
      'Access-Control-Allow-Methods': 'POST, OPTIONS',
      'Access-Control-Allow-Headers': 'Content-Type',
    };

    if (request.method === 'OPTIONS') {
      return new Response(null, { status: 204, headers: corsHeaders });
    }

    const url = new URL(request.url);
    if (request.method !== 'POST' || url.pathname !== '/notify-help-alert') {
      return new Response(JSON.stringify({ error: 'Not found' }), {
        status: 404,
        headers: { ...corsHeaders, 'Content-Type': 'application/json' },
      });
    }

    try {
      const { alertId, eventId } = await request.json();
      if (!alertId || !eventId) {
        return new Response(JSON.stringify({ error: 'Missing alertId or eventId' }), {
          status: 400,
          headers: { ...corsHeaders, 'Content-Type': 'application/json' },
        });
      }

      if (!env.FIREBASE_SERVICE_ACCOUNT) {
        return new Response(JSON.stringify({ error: 'Service account not configured' }), {
          status: 500,
          headers: { ...corsHeaders, 'Content-Type': 'application/json' },
        });
      }

      const serviceAccount = JSON.parse(env.FIREBASE_SERVICE_ACCOUNT);
      const projectId = serviceAccount.project_id;
      const accessToken = await getGoogleAccessToken(serviceAccount);

      // 1. Verificar que la alerta existe en Firestore y está activa
      const alertDoc = await fetchFirestoreDoc(projectId, accessToken, `help_alerts/${alertId}`);
      if (!alertDoc || extractString(alertDoc.fields?.status) !== 'active') {
        return new Response(JSON.stringify({ error: 'Active alert not found' }), {
          status: 404,
          headers: { ...corsHeaders, 'Content-Type': 'application/json' },
        });
      }

      const alertEventId = extractString(alertDoc.fields?.eventId);
      if (alertEventId !== eventId) {
        return new Response(JSON.stringify({ error: 'Event mismatch' }), {
          status: 400,
          headers: { ...corsHeaders, 'Content-Type': 'application/json' },
        });
      }

      const senderId = extractString(alertDoc.fields?.senderId);
      const senderName = extractString(alertDoc.fields?.senderName) || 'Un compañero';
      const partnerName = extractString(alertDoc.fields?.partnerName);
      const eventName = extractString(alertDoc.fields?.eventName) || 'Evento en curso';

      // 2. Obtener destinatarios del evento (confirmados o inscriptos, sin ausentes ni emisor)
      const eventDoc = await fetchFirestoreDoc(projectId, accessToken, `events/${eventId}`);
      if (!eventDoc) {
        return new Response(JSON.stringify({ error: 'Event not found' }), {
          status: 404,
          headers: { ...corsHeaders, 'Content-Type': 'application/json' },
        });
      }

      const confirmed = extractStringArray(eventDoc.fields?.confirmedStaffIds);
      const staff = extractStringArray(eventDoc.fields?.staffIds);
      const absent = new Set(extractStringArray(eventDoc.fields?.absentStaffIds));
      const basePool = confirmed.length > 0 ? confirmed : staff;
      const recipients = [...new Set(basePool)].filter(
        (uid) => uid !== senderId && !absent.has(uid),
      );

      if (recipients.length === 0) {
        return new Response(JSON.stringify({ sent: 0, recipients: 0 }), {
          status: 200,
          headers: { ...corsHeaders, 'Content-Type': 'application/json' },
        });
      }

      // 3. Leer tokens FCM de los destinatarios
      const tokenDocs = await Promise.all(
        recipients.map((uid) => fetchFirestoreDoc(projectId, accessToken, `fcm_tokens/${uid}`)),
      );
      const tokens = [
        ...new Set(
          tokenDocs
            .filter(Boolean)
            .flatMap((doc) => extractStringArray(doc.fields?.tokens)),
        ),
      ];

      if (tokens.length === 0) {
        return new Response(JSON.stringify({ sent: 0, recipients: recipients.length }), {
          status: 200,
          headers: { ...corsHeaders, 'Content-Type': 'application/json' },
        });
      }

      const title = `🚨 Ayuda urgente — ${eventName}`;
      const body = partnerName
        ? `${senderName} (Pareja: ${partnerName}) necesita asistencia ahora.`
        : `${senderName} necesita asistencia ahora.`;

      const dataPayload = {
        type: 'help_alert',
        alertId,
        eventId,
      };

      const results = await Promise.all(
        tokens.map((t) => sendFcmNotification(projectId, accessToken, t, title, body, dataPayload)),
      );

      const sent = results.filter((r) => r.ok).length;
      return new Response(
        JSON.stringify({ sent, totalTokens: tokens.length, recipients: recipients.length }),
        {
          status: 200,
          headers: { ...corsHeaders, 'Content-Type': 'application/json' },
        },
      );
    } catch (err) {
      return new Response(JSON.stringify({ error: err.message || 'Internal error' }), {
        status: 500,
        headers: { ...corsHeaders, 'Content-Type': 'application/json' },
      });
    }
  },
};
