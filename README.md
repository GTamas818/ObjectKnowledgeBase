# Object Knowledge Base

Az Object Knowledge Base egy PostgreSQL-adatbázissal működő tudáskezelő rendszer, amely egy webes adminisztrációs felületet és egy Androidos, kiterjesztett valóságot használó objektumfelismerő alkalmazást kapcsol össze.

## Fő komponensek

- **Backend:** Kotlin, Spring Boot, REST API, Flyway és PostgreSQL (`backend/`)
- **Webes felület:** React, TypeScript és Vite (`frontend/`)
- **Android-alkalmazás:** Kotlin, Jetpack Compose, ARCore és ML Kit (`ARObjectDetection/`)

## Kiegészítő prototípus

A `poc_testapp/` könyvtár egy különálló, kiegészítő Android-prototípust tartalmaz. Arra szolgált, hogy a mobilalkalmazás és a backend közötti API-kapcsolatot teszteljem. Nem része a tényleges projekt fő alkalmazásának, és a rendszer futtatásához nincs rá szükség; a fő Android-kliens az `ARObjectDetection/` könyvtárban található.

## Előfeltételek

- JDK 21 a backend futtatásához
- PostgreSQL-adatbázis
- Node.js és npm a frontend futtatásához
- Android Studio, Android SDK 36 és JDK 17 az Android-alkalmazás fordításához
- Internetkapcsolat az első Gradle/npm függőségek letöltéséhez, illetve a Gemini- és opcionális Gemma-funkciókhoz

A projektek saját Gradle Wrapperrel rendelkeznek, ezért külön Gradle-telepítés nem szükséges. Az Android AR-funkciók használatához ARCore-t támogató Android-eszköz vagy kompatibilis emulátor szükséges.

## Letöltés

```shell
git clone https://github.com/GTamas818/ObjectKnowledgeBase.git
cd ObjectKnowledgeBase
```

## Backend és PostgreSQL

### 1. Adatbázis létrehozása

Indítsd el a PostgreSQL-t, majd hozz létre egy `object_knowledge_base` nevű adatbázist. Például `psql` használatakor:

```sql
CREATE DATABASE object_knowledge_base;
```

A felhasználónevet és jelszót annak a PostgreSQL-felhasználónak megfelelően add meg, amely hozzáfér az adatbázishoz. A backend alapértelmezett kapcsolati címe a `backend/src/main/resources/application.yaml` fájlban található:

```text
jdbc:postgresql://localhost:5432/object_knowledge_base
```

### 2. Backend környezeti változók

Hozz létre egy `backend/.env` fájlt:

```env
DB_USERNAME=postgres
DB_PASSWORD=ide_kerul_a_postgres_jelszava
```

Az értékeket cseréld a saját PostgreSQL-beállításaidra. A backend a `.env` fájlt a futtatási könyvtárból olvassa be, ezért a parancsot a `backend` könyvtárból kell futtatni.

### 3. Backend indítása

Windows PowerShellből:

```powershell
cd backend
.\gradlew.bat bootRun
```

macOS/Linux rendszeren:

```shell
cd backend
./gradlew bootRun
```

Az API alapértelmezés szerint a `http://localhost:8080` címen érhető el. Első indításkor a Flyway automatikusan lefuttatja a `backend/src/main/resources/db/migration/` mappában lévő adatbázis-migrációkat.

## Webes frontend

A frontend API-címe a `frontend/src/api/axios.ts` fájlban van beállítva:

```text
http://localhost:8080/api
```

Ha a backend másik gépen vagy porton fut, ezt az értéket módosítsd. A frontend jelenlegi beállítása nem igényel külön `.env` fájlt.

Új terminálban, a projekt gyökérkönyvtárából:

```powershell
cd frontend
npm ci
npm run dev
```

A Vite kiírja a helyi webcímet, általában `http://localhost:5173`. A webes felület használatához a backendnek és az adatbázisnak is futnia kell.

## Android-alkalmazás

Android Studio-ban nyisd meg a projekt `ARObjectDetection` könyvtárát, telepítsd az Android SDK 36-ot, majd végezd el a Gradle-szinkronizálást. Az Android Studio rendszerint automatikusan létrehozza az `ARObjectDetection/local.properties` fájlt az SDK útvonalával. A fájlnak az Android-projekt gyökerében kell lennie, nem az `app` almappában.

### Gemini API-kulcs

A felhőalapú Gemini-funkcióhoz add hozzá a következő sort az `ARObjectDetection/local.properties` fájlhoz:

```properties
GEMINI_API_KEY=IDE_IRD_A_SAJAT_API_KULCSODAT
```

Példa a fájl teljes felépítésére Windows rendszeren:

```properties
sdk.dir=C:/Users/FELHASZNALO/AppData/Local/Android/Sdk
GEMINI_API_KEY=IDE_IRD_A_SAJAT_API_KULCSODAT
```

Az `sdk.dir` értékét igazítsd az Android SDK tényleges helyéhez.

### Android API-cím beállítása

Az Android-alkalmazás backendcíme az `ARObjectDetection/app/src/main/java/hu/bme/aut/arobjectdetection/java/data/remote/ApiConfig.kt` fájlban található, a `BASE_URL` értékeként. Ezt saját környezetedhez kell igazítani.

- **Android Studio-emulátorról** a számítógép `localhost` címe általában `http://10.0.2.2:8080/` formában érhető el.
- **Valódi telefonról** add meg a backendgépet elérő helyi hálózati IP-címet, például `http://192.168.1.25:8080/`. A telefon és a számítógép legyen ugyanazon a hálózaton, és a tűzfal engedje a 8080-as port elérését.

A `BASE_URL` végén maradjon `/`.

## Tesztek futtatása

### Backend

A `backend` könyvtárból:

```powershell
.\gradlew.bat test
```

A Testcontainers-alapú integrációs tesztekhez Docker is szükséges.

### Frontend

A `frontend` könyvtárból:

```powershell
npm test -- --run
```

A Playwright-alapú böngészőtesztekhez:

```powershell
npm run test:e2e
```

Az írási műveleteket végző E2E-teszt csak kifejezett engedéllyel fut. Kizárólag helyi fejlesztői adatbázison használd, ne megosztott vagy éles rendszeren:

```powershell
$env:E2E_ALLOW_WRITES = "true"
npm run test:e2e
```

### Android

Az `ARObjectDetection` könyvtárból:

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

Az instrumentációs tesztekhez elindított emulátor vagy csatlakoztatott Android-eszköz szükséges.

## Hibaelhárítás

- **A backend nem indul el:** ellenőrizd, hogy fut-e a PostgreSQL, létezik-e az `object_knowledge_base` adatbázis, és helyesek-e a `backend/.env` értékei. A backend indításakor a `backend` könyvtár legyen az aktuális munkakönyvtár.
- **Az Android SDK nem található:** ellenőrizd az `ARObjectDetection/local.properties` fájl `sdk.dir` sorát, vagy nyisd meg a projektet Android Studio-ban, és telepítsd az SDK 36-ot.
- **Az Android-alkalmazás nem éri el a backendet:** ellenőrizd az `ApiConfig.kt` `BASE_URL` értékét. Emulátoron a `10.0.2.2`, valódi telefonon a számítógép helyi hálózati IP-címe használandó.
- **Az objektumfelismerés modellhibát jelez:** ellenőrizd, hogy a `mobilenet_v2.tflite` fájl a ```text ARObjectDetection/app/src/main/assets/mobilenet_v2.tflite``` útvonalon megtalálható-e.
- **A Gradle vagy npm függőségek nem töltődnek le:** ellenőrizd az internetkapcsolatot, majd próbáld újra a megfelelő wrapper- vagy npm-parancsot.
