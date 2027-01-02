# AMAF Imamo Tech — Android (Kotlin + Jetpack Compose + Firebase)

Package : `mg.sitraka.fiangonana` · Projet Firebase : `fiangonana-mivantana`

## Menu admin ihany (v2.1)
- **Registre en ligne** (WebView acmsnet.org, pejy novangiana voatahiry offline), **Naoty** (sous-titre loko + votoatiny, PDF), **Komity** (CO/CE + laharana, mpitarika, tonga, fotoam-bavaka, laha-dinika, tatitra ara-bola, fivoriana, PDF).
- Soloy ny Firestore rules amin'ny `firestore.rules` (ao amin'ny Firebase roa) mba ho admin ihany no mahita ny `notes` sy `committees`.

## App roa avy amin'ny code iray (flavors)
- `imamo` → **AMAF Imamo Tech** (`mg.sitraka.fiangonana`, Firebase `fiangonana-mivantana`) — JSON: `app/src/imamo/google-services.json`
- `andranofeno` → **AMAF Andranofeno Tech** (`mg.sitraka.andranofeno`, Firebase `amaf-andranofeno`) — JSON: `app/src/andranofeno/google-services.json`
- Ny anarana dia ao amin'ny `app/src/<flavor>/res/values/strings.xml`. Ny workflow dia manao APK + AAB ho an'ny roa.

## Vaovao (version 1.1)
- Design vaovao 3D (bandeau manga + onja volamena, cartes mamirapiratra), icône vaovao, minSdk 21 (Android 5.0+).
- Anarana maromaro isaky ny andraikitra (diakona miasa, sampana, loholona...) + fisafidianana avy amin'ny lisitry ny admin na soratana tanana.
- Fampahatsiahivana: andro iray mialoha (17:00) sy ny andro mihitsy (07:00), mahay manaiky diso fanoratra kely amin'ny anarana.
- Export PDF: fandaharana (pejy iray isaky ny daty), Diakona miasa (pejy iray), Vavaka (pejy iray isaky ny andro).

## 1. Alefaso ao amin'ny GitHub
1. Mamorona repository (private no tsara).
2. Ampidiro ny votoatin'ity zip ity (miaraka amin'ny lahatahiry `.github`).
3. Push amin'ny branch `main`. Ao amin'ny **Actions → Build AMAF Imamo Tech** dia hisy fichier **AMAF-Imamo-Tech** (APK + AAB) azo alaina rehefa vita (~5-8 min).

> Ny keystore (`keystore/amaf-release.jks`) dia ampiasaina hanasonia ny APK mba ho mitovy foana ny signature isaky ny build (azo atao ny manavao app tsy mamafa). Tehirizo tsara ity fichier ity sy ny `keystore/keystore.properties`. 
> SHA-1: B0:C1:90:E7:7E:DD:75:5B:4C:EE:27:06:AF:52:AF:2A:D4:00:7D:83

## 2. Firestore Rules (MIVADIKA — soloy ny teo aloha)
Ao amin'ny Firebase → Firestore → **Règles**, apetraho ny votoatin'ny `firestore.rules` dia tsindrio **Publier**.
Izy io no mamerina ny hafatra ho hita ho an'ny admin fotsiny, ary ny mpampiasa dia afaka mandefa hafatra fotsiny.

## 3. Admin
- Authentication: `Anonyme` + `E-mail/Mot de passe` aktivo.
- Mamorona utilisateur admin, dia ao amin'ny Firestore: collection `admins` → document ID = **UID** an'ilay utilisateur → champ `role` = `admin`.

## 4. Notification Maika
- Mandeha ho azy rehefa misy internet ny finday: ny app dia manamarina isaky ny ~15 minitra (na dia hidy aza ny app).
- **Instantanée (tsy voatery):** ao amin'ny `functions/` dia misy Cloud Function. Mila plan **Blaze** (maimaim-poana raha kely) ary `firebase deploy --only functions`.

## 5. Zavatra tsara fantarina
- Alarme Sabata: miankina amin'ny daty/ora/toerana (coarse) ao amin'ny finday, tsy mila internet. Andramo amin'ny bokotra "Andramo ny alarme" ao amin'ny pejy **Sabata**.
- Anarana: ao amin'ny drawer → "Ny anarako" (ampiasaina amin'ny fampahatsiahivana andro iray mialoha).
- Lisitry ny mpivavaka: drawer admin → "Lisitry ny mpivavaka (.txt)".
- Rotation fixe: drawer admin → "Rotation fixe Sabata".
