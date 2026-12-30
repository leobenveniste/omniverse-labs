"""Deploy Nubo AAB, store listings (en-US & es-419), and graphics to Google Play Console."""

import json
import os
import sys
from pathlib import Path

if sys.platform == "win32":
    try:
        sys.stdout.reconfigure(encoding="utf-8")
        sys.stderr.reconfigure(encoding="utf-8")
    except Exception:
        pass

from google.auth.transport.requests import Request
from google.oauth2.credentials import Credentials
from googleapiclient.discovery import build
from googleapiclient.errors import HttpError
from googleapiclient.http import MediaFileUpload

PACKAGE_NAME = "com.omniverselabs.nubo"
TOKEN_PATH = Path.home() / ".config" / "omniverse_labs" / "play_oauth_token.json"
SCOPES = ["https://www.googleapis.com/auth/androidpublisher"]

ROOT = Path(__file__).resolve().parent.parent
NUBO = ROOT / "apps" / "nubo"
AAB_PATH = NUBO / "build" / "app" / "outputs" / "bundle" / "release" / "app-release.aab"
STORE_EN = NUBO / "store_assets" / "play_store"
STORE_ES = STORE_EN / "es"

RELEASE_NOTES = [
    {
        "language": "en-US",
        "text": "Added Guest Mode (full access, no saving), neutral age screen, child-safe mode, parental gate for purchases, Google Sign-In release fix, flag language selectors, and new Nubo icon.",
    },
    {
        "language": "es-419",
        "text": "Se agregó Modo Invitado (acceso total, sin guardar), pantalla neutral de edad, modo infantil seguro, control parental en compras, corrección de Google Sign-In y nuevo ícono de Nubo.",
    },
]

LISTINGS = {
    "en-US": {
        "title": "Nubo: Cozy Cloud Pet",
        "shortDescription": "Care for your cozy 3D cloud pet across 4 rooms, mini-games & outfits!",
        "fullDescription": (
            "Meet Nubo — your pure, cozy 3D cloud companion!\n\n"
            "Step into a soothing pastel world built for quick daily smiles. Feed Nubo sweet treats, "
            "give bubbly spa baths, tuck your little cloud in for Dream XP, dress it up in adorable outfits, "
            "and chase high scores across three bite-sized arcade mini-games.\n\n"
            "FOUR COZY ROOMS\n"
            "• Living Room — Pet Nubo for sparkles, laughter, and instant joy.\n"
            "• Kitchen — Drag tasty snacks and treats to keep hunger happy.\n"
            "• Spa — Scrub Nubo clean to burst fluffy bubbles and earn rewards.\n"
            "• Bedroom — Dim the lamp at night and watch Nubo drift into Dream XP.\n\n"
            "THREE MINI-GAMES IN THE ARCADE\n"
            "• Snack Drop — Catch sweet treats and dodge burnt toast.\n"
            "• Sky Hop — Bounce up fluffy clouds to collect shiny Coins.\n"
            "• Match Rush — Pop 3+ cozy tiles before the timer runs out.\n\n"
            "OUTFITS, ROOMS & STARLIGHT CAPSULE\n"
            "• Collect cute skins, hats, and cozy room themes in the Wardrobe.\n"
            "• Spin the Starlight Capsule with Coins or Gems for surprise rewards.\n"
            "• Transparent drop rates and duplicate Stardust conversion built right in.\n\n"
            "DAILY GIFTS, QUESTS & CLOUD SYNC\n"
            "• Complete simple daily quests and keep your streak glowing for bonus Gems.\n"
            "• Sign in with Google to safely sync Nubo, outfits, and high scores in the cloud.\n"
            "• Compete gently on leaderboards and unlock Google Play Games achievements.\n\n"
            "Designed for calm, feel-good sessions anytime you need a soft break."
        ),
        "dir": STORE_EN,
    },
    "es-419": {
        "title": "Nubo: Tu Mascota Nube",
        "shortDescription": "Cuida a tu nube 3D en 4 salas acogedoras, con minijuegos y atuendos.",
        "fullDescription": (
            "Conoce a Nubo — ¡tu compañero nube 3D más tierno y acogedor!\n\n"
            "Entra a un mundo pastel relajante pensado para sacarte una sonrisa cada día. "
            "Dale snacks deliciosos, prepárale baños llenos de espuma, acuéstalo para ganar XP de sueño, "
            "vístelo con atuendos adorables y supera tus récords en tres minijuegos arcade rápidos.\n\n"
            "CUATRO SALAS ACOGEDORAS\n"
            "• Salón — Acaricia a Nubo para llenar la pantalla de brillos y alegría.\n"
            "• Cocina — Arrastra dulces y treats para mantenerlo bien alimentado.\n"
            "• Spa — Frota a Nubo para hacer burbujas esponjosas y ganar recompensas.\n"
            "• Dormitorio — Apaga la lámpara de noche y deja que Nubo descanse.\n\n"
            "TRES MINIJUEGOS EN EL ARCADE\n"
            "• Lluvia Dulce — Atrapa dulces y esquiva las tostadas quemadas.\n"
            "• Salto Nuboso — Salta entre nubes esponjosas para juntar Monedas.\n"
            "• Combo Cozy — Une 3 o más fichas antes de que se acabe el tiempo.\n\n"
            "ATUENDOS, SALAS Y CÁPSULA ESTELAR\n"
            "• Colecciona skins, sombreros y estilos de salas en el Vestidor.\n"
            "• Gira la Cápsula Estelar con Monedas o Gemas para descubrir sorpresas.\n"
            "• Incluye probabilidades visibles y conversión de repetidos a Polvo Estelar.\n\n"
            "REGALOS DIARIOS, MISIONES Y NUBE\n"
            "• Completa misiones diarias simples y mantén tu racha para ganar Gemas extra.\n"
            "• Inicia sesión con Google para guardar a Nubo, sus atuendos y tus récords.\n"
            "• Sube en los rankings y desbloquea logros con Google Play Games.\n\n"
            "Hecho para momentos tranquilos y reconfortantes cada vez que necesites una pausa."
        ),
        "dir": STORE_ES,
    },
}


def get_service():
    if not TOKEN_PATH.exists():
        raise FileNotFoundError(f"OAuth token not found at {TOKEN_PATH}")
    data = json.loads(TOKEN_PATH.read_text(encoding="utf-8"))
    creds = Credentials(
        token=data.get("access_token"),
        refresh_token=data.get("refresh_token"),
        token_uri="https://oauth2.googleapis.com/token",
        client_id=data.get("client_id"),
        client_secret=data.get("client_secret"),
        scopes=SCOPES,
    )
    if creds.expired or not creds.valid:
        creds.refresh(Request())
        data["access_token"] = creds.token
        TOKEN_PATH.write_text(json.dumps(data, indent=2), encoding="utf-8")
    return build("androidpublisher", "v3", credentials=creds, cache_discovery=False)


def upload_images(edits, edit_id: str, lang: str, img_dir: Path, include_icon: bool) -> None:
    if include_icon:
        icon_path = STORE_EN / "icon_512x512.png"
        edits.images().deleteall(
            packageName=PACKAGE_NAME, editId=edit_id, language=lang, imageType="icon"
        ).execute()
        edits.images().upload(
            packageName=PACKAGE_NAME,
            editId=edit_id,
            language=lang,
            imageType="icon",
            media_body=MediaFileUpload(str(icon_path), mimetype="image/png"),
        ).execute()
        print(f"   ✅ [{lang}] Uploaded icon_512x512.png")

    fg_path = img_dir / "feature_graphic_1024x500.png"
    edits.images().deleteall(
        packageName=PACKAGE_NAME, editId=edit_id, language=lang, imageType="featureGraphic"
    ).execute()
    edits.images().upload(
        packageName=PACKAGE_NAME,
        editId=edit_id,
        language=lang,
        imageType="featureGraphic",
        media_body=MediaFileUpload(str(fg_path), mimetype="image/png"),
    ).execute()
    print(f"   ✅ [{lang}] Uploaded feature_graphic_1024x500.png")

    edits.images().deleteall(
        packageName=PACKAGE_NAME, editId=edit_id, language=lang, imageType="phoneScreenshots"
    ).execute()
    for shot in sorted(img_dir.glob("screenshot_0*.png")):
        edits.images().upload(
            packageName=PACKAGE_NAME,
            editId=edit_id,
            language=lang,
            imageType="phoneScreenshots",
            media_body=MediaFileUpload(str(shot), mimetype="image/png"),
        ).execute()
        print(f"   ✅ [{lang}] Uploaded {shot.name}")


def assign_track(edits, edit_id: str, track: str, version_code: int, status: str = "completed") -> None:
    body = {
        "track": track,
        "releases": [
            {
                "name": f"1.0.0 ({version_code})",
                "versionCodes": [str(version_code)],
                "status": status,
                "releaseNotes": RELEASE_NOTES,
            }
        ],
    }
    edits.tracks().update(
        packageName=PACKAGE_NAME, editId=edit_id, track=track, body=body
    ).execute()
    print(f"   ✅ Assigned versionCode {version_code} to [{track.upper()}] (status={status})")


def main() -> None:
    if not AAB_PATH.exists():
        print(f"[ERROR] AAB not found: {AAB_PATH}")
        sys.exit(1)

    service = get_service()
    edits = service.edits()
    edit_id = edits.insert(body={}, packageName=PACKAGE_NAME).execute()["id"]
    print(f"Created Play Edit session: {edit_id}")

    try:
        # 1. Upload AAB
        print(f"\n1. Uploading AAB ({AAB_PATH.stat().st_size / (1024*1024):.1f} MB)...")
        bundle = edits.bundles().upload(
            packageName=PACKAGE_NAME,
            editId=edit_id,
            media_body=MediaFileUpload(str(AAB_PATH), mimetype="application/octet-stream", resumable=True),
        ).execute()
        version_code = bundle["versionCode"]
        print(f"   ✅ Uploaded versionCode {version_code}")

        # 2. Assign to INTERNAL and ALPHA (closed beta)
        # Note: draft apps on Google Play only accept status="draft" releases via API
        print("\n2. Updating tracks (status=draft for draft app)...")
        assign_track(edits, edit_id, "internal", version_code, "draft")
        assign_track(edits, edit_id, "alpha", version_code, "draft")

        # 3. Update listings & graphics for en-US and es-419
        print("\n3. Updating store listings and graphics...")
        for lang, cfg in LISTINGS.items():
            edits.listings().update(
                packageName=PACKAGE_NAME,
                editId=edit_id,
                language=lang,
                body={
                    "language": lang,
                    "title": cfg["title"],
                    "shortDescription": cfg["shortDescription"],
                    "fullDescription": cfg["fullDescription"],
                },
            ).execute()
            print(f"   ✅ [{lang}] Updated text listing: {cfg['title']}")
            upload_images(edits, edit_id, lang, cfg["dir"], include_icon=(lang == "en-US"))

        # 4. Commit edit
        print("\n4. Committing Play Console edit...")
        try:
            edits.commit(packageName=PACKAGE_NAME, editId=edit_id).execute()
            print("🎉 SUCCESS! Committed AAB, internal & alpha tracks, listings, and graphics.")
        except HttpError as e:
            err_text = e.content.decode("utf-8", errors="replace")
            print(f"[WARN] Commit failed with completed status: {err_text}")
            print("Retrying with changesNotSentForReview=True...")
            edits.commit(
                packageName=PACKAGE_NAME,
                editId=edit_id,
                changesNotSentForReview=True,
            ).execute()
            print("🎉 SUCCESS! Committed with changesNotSentForReview=True (review manually in Play Console).")
    except Exception:
        try:
            edits.delete(packageName=PACKAGE_NAME, editId=edit_id).execute()
        except Exception:
            pass
        raise


if __name__ == "__main__":
    main()
