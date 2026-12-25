# TreeCalc — Google Play felülvizsgálat

**Dátum:** 2026. augusztus 23.  
**Csomagnév:** `com.lkovari.mobile.apps.treecalc`  
**Verzió a kódban:** 1.1.0 (`versionCode` 3)  
**targetSdk / compileSdk:** 36  
**Szempont:** a Google Play szabályzata, a Play Console feltöltési követelményei, az előzetes indítási jelentés (pre-launch) és a bolti listázás minősége.

Ez nem a Play automata döntése, hanem ugyanazon szempontok szerinti audit. Ahol a Console a feltöltést elutasítja, azt **Kritikus**nak jelöltem. Ahol a recenzens vagy a pre-launch jelentés szokott fennakadni, az **Magas**.

---

## Mit javíts először

A feltöltés előtt **ezeket kell megcsinálni**, ebben a sorrendben:

1. **Cseréld le a Play-képernyőképeket.** Több fájl nem felel meg a Console szabályainak (túl keskeny, 2:1-nél magasabb arány, alfa-csatornás PNG). Valódi készülékről vagy emulátorról, **1080×1920**, JPEG vagy 24 bites PNG, **alfa nélkül**.
2. **Ne a splash legyen a fő képernyőkép**, és ne „stand-in” / generált mockupot tölts fel. A szabályzat szerint a képernyőképeknek a **tényleges alkalmazást** kell mutatniuk.
3. **Tableten / foldable-ön ellenőrizd fekvő módban.** A `targetSdk 36` tableten **figyelmen kívül hagyja** a portrézárolást. A billentyűzet fekvőben eltűnhet vagy használhatatlanná válhat.
4. **Töltsd ki a Data safety űrlapot** a adatvédelmi tájékoztatóval összhangban, és döntsd el: `allowBackup="false"`, vagy írd bele a policyba az Android automatikus biztonsági mentését.
5. **Tegyél adatvédelmi linket a Névjegy képernyőre**, és ellenőrizd, hogy a GitHub Pages-en lévő policy szövege megegyezik a repo `docs/website/privacy.html` fájljával.
6. **Release AAB-t** (`minify` + `shrinkResources`) telepítsd és menj végig: számolás, bázisváltás, fa, súgó, névjegy, GitHub-link, e-mail.
7. A Console-ban: **IARC tartalmi besorolás**, célközönség (**nem gyerekalkalmazás**), hirdetés: **Nincs**, adatvédelmi URL, kapcsolati e-mail.

A `targetSdk 36` már megvan — ez 2026. augusztus 31. után kötelező. Ezen a ponton **nem** ez a blokkoló.

---

## Ami rendben van

Ezeket a Play recenzens jellemzően **nem** kéri számon, sőt előny:

| Tétel | Állapot |
| --- | --- |
| Cél API-szint | 36 — megfelel a 2026. augusztus 31-i kötelezettségnek |
| Veszélyes jogosultságok | Nincs `INTERNET`, kamera, hely, tárhely, SMS |
| Hirdetés / analitika / nyomkövető SDK | Nincs |
| Bejelentkezés / fiók | Nincs |
| Magas felbontású ikon | `docs/play-listing/app-icon-512.png` — 512×512, RGB, alfa nélkül |
| Funkciógrafika | `docs/play-listing/feature-graphic.png` — 1024×500, RGB (ez a kötelező méret) |
| Adatvédelmi oldal | Nyilvánosan elérhető: [treecalc-privacy-policy.html](https://lkovari.github.io/KLHome/assets/bigfiles/treecalc-privacy-policy.html) |
| Valós funkció | Infix számológép, postfix, kifejezésfa — nem üres sablon és nem WebView-burkoló |
| Nyelvek a listázásban | Angol és magyar szöveg a `STORE_LISTING.md`-ben |
| 16 KB-os oldalméret | Nincs natív `.so` — a 16 KB-os követelmény szempontjából alacsony kockázat |
| Activity export | Csak a splash `exported="true"` (LAUNCHER); a `MainActivity` nem exportált |
| Release zsugorítás | `isMinifyEnabled` + `isShrinkResources` be van kapcsolva |

---

## Kritikus

Ezek **feltöltést vagy policy-elutasítást** okozhatnak. Feltöltés előtt javítsd.

### K1 — A számológép-képernyőkép túl kicsi, és sérti a 2:1 arányt

**Fájl:** `docs/play-listing/screenshot-calculator.png` (303×681, RGBA)

A Play Console telefon-képernyőképre:

- bármelyik oldal legalább **320 px**;
- a hosszabb oldal **legfeljebb kétszerese** a rövidebbnek (max 2:1).

303 px **320 alatt van**. 681 / 303 ≈ **2,25**, ami **2:1 fölött** van. A Console ezt a fájlt **nem fogadja el**.

**Javítás:** készíts új képet, ajánlott **1080×1920** (9:16). JPEG vagy 24 bites PNG, alfa nélkül.

### K2 — Több képernyőkép alfa-csatornás PNG, és/vagy 2:1 fölötti arány

A Play **JPEG vagy 24 bites PNG-t** kér, **alfa nélkül**.

| Fájl | Méret | Probléma |
| --- | ---: | --- |
| `screenshot-calculator.png` | 303×681 RGBA | &lt; 320 px, arány &gt; 2:1, alfa |
| `screenshot-tree.png` | 340×752 RGBA | arány ≈ 2,21, alfa |
| `screenshot-about.png` | 348×742 RGBA | arány ≈ 2,13, alfa |
| `screenshot-help.png` | 346×737 RGBA | arány ≈ 2,13, alfa |
| `screenshot-splash.png` | 588×806 RGBA | alfa; ráadásul splash (lásd M1) |
| `screenshot-hex.png` | 1080×1920 RGB | **megfelel** |
| `screenshot-binary.png` | 1080×1920 RGB | **megfelel** |

**Javítás:** minden feltöltött képernyőkép legyen 1080×1920 (vagy más 9:16, 320–3840 px között), RGB JPEG/PNG, **átlátszóság nélkül**. A hex és binary már jó mintának.

### K3 — A listázás saját dokumentációja szerint a képek csak „stand-in”-ek

A `docs/play-listing/STORE_LISTING.md` ezt írja:

> Prefer screenshots taken on a real device after the latest build. Generated files in this folder are stand-ins only.

A [Metadata](https://support.google.com/googleplay/android-developer/answer/9898842) és a [Deceptive Behavior](https://support.google.com/googleplay/android-developer/answer/9888077) szabályzat: a képernyőképeknek a **tényleges alkalmazást** kell ábrázolniuk. Ha a feltöltött kép mockup, régi UI, vagy nem egyezik a beküldött AAB-bel, a recenzens **félrevezető listázás** miatt visszadobhatja.

**Javítás:** a feltöltés **ugyanabból a release buildből** készüljön, mint az AAB. Töröld vagy cseréld a stand-in fájlokat, hogy véletlenül se a régieket töltsd fel.

### K4 — Data safety és adatvédelmi szöveg: a Console-ban ki kell tölteni, és egyeznie kell a kóddal

Minden alkalmazásnak van **Data safety** űrlapja, akkor is, ha semmit nem gyűjt. Az űrlapnak **egyeznie kell** a privacy policyval és a tényleges viselkedéssel.

A kód:

- nem kér hálózatot, nincs analitikai SDK;
- a témát **helyben** tárolja (`DataStore`);
- `android:allowBackup="true"`, a `backup_rules.xml` / `data_extraction_rules.xml` **üres**.

Üres backup-szabályok mellett az Android **alapértelmezett Auto Backup** a felhasználó Google-fiókjába mentheti az alkalmazás adatait (beleértve a téma-preferenciát). A policy azt mondja: csak helyi beállítás, nincs feltöltés. Ez **ellentmondás** lehet, ha a Data safety-ben „semmilyen adat nem kerül el a készülékről”-t jelölsz, miközben a rendszeres biztonsági mentés be van kapcsolva.

**Javítás (válassz egyet):**

- `android:allowBackup="false"`, és a extraction/backup szabályokban zárd ki a felhőmentést — ez illik a mostani policyhoz; **vagy**
- hagyd a mentést, és a policy + Data safety **említse** az Android automatikus biztonsági mentését (alkalmazásbeállítások, a felhasználó saját Google-fiókja, nem a te szervered).

A Névjegy képernyőn **nincs adatvédelmi link**. Recenzens és felhasználó is a Play-listázás URL-jét használja; in-app link ettől még elvárás a jó gyakorlat szerint, és csökkenti a „hiányzó policy” jellegű kérdéseket.

**Javítás:** a Névjegyen legyen koppintható URL ugyanarra a GitHub Pages oldalra, amit a Console-ba írsz.

---

## Magas

Ezeket a pre-launch jelentés, a tabletes recenzió vagy a listázás minősége szokta felhozni. Nem mindig automatikus elutasítás, de **érdemes a feltöltés előtt** megcsinálni.

### M1 — Splash képernyőkép a boltban

A `screenshot-splash.png` 3 másodperces indítóképernyőt mutat. A Play a képernyőképeken a **használatot** várja (számolás, fa, bázisok). A splash nem mutatja a terméket, és a `STORE_LISTING.md` szerint a generált fájlok csak helykitöltők.

**Javítás:** a splash-t **ne** tedd a listázás első (vagy egyetlen) képei közé. Első két kép: számológép kifejezéssel, és a kifejezésfa postfix tokenekkel.

### M2 — `targetSdk 36` + portrézárolás tableten nem érvényes

A manifest és a kód is portrét kényszerít (`screenOrientation="portrait"`, `requestedOrientation = PORTRAIT`). Android 16 / API 36 **legalább 600 dp** szélességű kijelzőn (tablet, foldable belső képernyő, asztali ablak) **figyelmen kívül hagyja** ezt.

A billentyűzet sok sort és `squareKeySize = min(szélesség, magasság)` logikát használ. Fekvő tableten a maradék magasság kicsi: a négyzetes gombok **0 dp**-re eshetnek, és a számjegyek **eltűnnek**. Ez a pre-launch tabletes eszközein „az alkalmazás nem működik” jellegű hibának látszik.

**Javítás:**

- tervezz **fekvő / széles** elrendezést (billentyűzet + kijelző egymás mellett), **vagy**
- ideiglenesen (csak API 36-ig): `android.window.PROPERTY_COMPAT_ALLOW_RESTRICTED_RESIZABILITY` — ez **API 37-től megszűnik**, tehát nem hosszú távú megoldás;
- ha csak telefont célozol: a Play Console-ban szűkítsd a form factorokat, és/vagy `<supports-screens>` — tableten akkor se legyen törött UI, ha valaki mégis telepíti.

**Javaslat:** a kompatibilitási opt-out helyett **adaptív fekvő nézet**. A 36-os célzás miatt ez most aktuális, nem jövőbeli.

### M3 — Nincs 7 és 10 hüvelykes tabletes képernyőkép

A telefonos listázáshoz elég **legalább 2** képernyőkép (ha a fájlok érvényesek). Tabletes listázáshoz / kiemeléshez a Play **legalább 4** darab, 1080 px feletti 16:9 vagy 9:16 képet ajánl 7" és 10" kategóriában.

Ha a alkalmazás tableten elérhető (alapból igen), a bolt tableten a **telefonos** képeket nyújtja. Rossz első benyomás, és a large-screen minőségi program sem lát tabletes anyagot.

**Javítás:** ha tableten maradsz: készíts külön 7" és 10" szettet a **tényleges tabletes UI-ról** (ne telefonképet nagyíts). Ha nem támogatod: zárd ki a tabletet a Console eszközkatalógusában, és javítsd a fekvő elrendezést akkor is, mert a foldable nem csak „tablet”.

### M4 — Három másodperces splash minden indításkor

`SplashActivity`: `delay(500)`, utána `MainActivity`. A Play minőségi irányelvei szerint az indítóképernyő **ne tartsa fel** a belépést. Recenzens ritkán utasít el emiatt, de a pre-launch „lassú indítás”, és a felhasználók 1 csillagot adnak rá.

**Javítás:** a splash legyen a rendszer cold startja (max ~300–500 ms), vagy hagyd el a külön Activityt. A 3 másodperc **szándékos várakoztatás**, nem betöltés.

### M5 — Kis érintési célok, TalkBack a billentyűzeten

A billentyűzet `LocalMinimumInteractiveComponentSize = Unspecified`. A tömör sorok magassága **22–28 dp**. Az Android akadálymentesítési cél **48 dp**. A pre-launch Accessibility scanner ezt **tömegesen** jelzi.

A gomboknak nincs külön `contentDescription`-je; a TalkBack a látható szöveget olvassa (`Tst`, `Lsh`, `Xor` magyarul is angolul marad).

**Javítás:** legalább 48 dp érintési cél (vagy görgethető / két módú billentyűzet kicsi képernyőn). A `Tst`, memória- és bitenkénti gombokhoz magyar/angol `contentDescription`.

### M6 — Release build ellenőrzése a feltöltés előtt

A release `minify` + `shrinkResources`. Compose-nál ez általában megy, de a Play **a release AAB-t** futtatja, nem a debugot. Ha egy szabály elnyeli a motort vagy a DataStore-t, a recenzens **összeomlást** lát.

**Javítás:** `./gradlew :app:assembleRelease` (vagy `bundleRelease`), telepítés, teljes kézi kör. A `proguard-rules.pro` már tartja az `engine` csomagot — ez jó; ettől még a UI-réteget is ellenőrizni kell.

---

## Közepes

Ezek nem tipikus elutasítási okok, de a listázás, a magyar felhasználó és a policy-konzisztencia szempontjából javítandók.

### C1 — Magyar fordítás hiányos a billentyűzeten

A `values-hu/strings.xml`-ben `Xor`, `Lsh`, `Tst` **nincs lefordítva** (szándékos rövidítésnek tűnik). A súgó `Fok/Rad` gombról beszél, a gomb felirata `Fok` / `Rad`. A recenzens magyar készüléken **kevert nyelvű** UI-t lát.

**Javítás:** vagy maradjon minden billentyű nemzetközileg rövid (és a súgó egyezzen), vagy legyen következetes magyar (`Tst` → `Minta` / `Teszt`, `Lsh` → `Bal` stb.). A súgó szövege egyezzen a tényleges gombbal.

### C2 — Az élő adatvédelmi oldal és a repo szövege eltérhet

A repo `docs/website/privacy.html` 2026. augusztus 20-i dátumú, e-mailes kapcsolattal. A GitHub Pages-en lévő oldal **létezik**, de a fetch alapján a kapcsolat/ magyarázat blokkok **nem teljesen azonosak** a helyi fájllal. A Play a Console-ba írt URL-t olvassa.

**Javítás:** a Pages-re **ugyanaz** a HTML menjen ki, mint a repo. Minden AAB-feltöltés előtt nyisd meg inkognitóban az URL-t.

### C3 — A weboldal azt írja, hogy a TreeCalc már a Playen van

A `docs/website/index.html`: „TreeCalc is published on Google Play…”. Ha a csomag **még nincs** élesben, ez valótlan állítás (web, nem APK-policy). Ha már kint van, rendben.

**Javítás:** első publikálás előtt: „Coming to Google Play” / „Hamarosan a Google Playen”. Élesítés után a Play Store csomaglink.

### C4 — Nincs in-app adatvédelmi hivatkozás

Lásd K4. Itt a közepes rész: a policy URL a Console-ban kötelező; az alkalmazáson belül a Névjegy a természetes hely.

### C5 — „Oktató” + „a fiaimnak készítettem” vs. Designed for Families

A Névjegy: az asztali verziót 2005-ben a fiaidnak készítetted. A privacy: **nem kifejezetten gyermekeknek** készült. Ez helyes, **ha** a Console-ban:

- **nem** jelölöd be a Designed for Families / elsősorban 13 év alattiakat;
- az IARC kérdőívben általános közönség, nem „gyerekalkalmazás”.

Ha véletlenül Families-be teszel egy ilyen szöveget, extra COPPA/Families kötelezettségek járnak, amikre a mostani policy **nincs** felkészítve.

**Javítás:** célközönség 18+ vagy „minden kor, nem gyerekeknek tervezve”. Az About történelmi mondata maradhat.

### C6 — Kategória és rövid leírás

A termék **eszköz + oktatás**. A Console-ban egy fő kategória van. Ha „Oktatás”, a recenzens tananyagot vár; ha „Eszközök”, a fa bemutató jellege a leírásban legyen világos (ez már benne van a teljes leírásban).

Rövid leírás (80 karakter) az `STORE_LISTING.md`-ben belefér. Ügyelj, hogy a Console-ba **ugyanez** kerüljön, kulcsszóhalmozás nélkül.

### C7 — A `Tst` gomb a listázásban nincs magyarázva

A súgóban benne van, a bolti rövid leírásban nincs. Nem policy-hiba; a képernyőképen látszó `Tst` kérdéses lehet. Egy mondat a teljes leírásban: a Tst mintakifejezést ír be.

---

## Alacsony

Minőség, nem Play-blokkoló.

### A1 — Az ikon fát mutat, számolást nem

A 512-es ikon geometrikus fa, pasztell körökkel. Jól skálázódik. A boltban a „számológép” kategóriában kevésbé felismerhető. Nem elutasítási ok.

**Opcionális:** egy diszkrét `+` / csomópont a fán.

### A2 — Automatikus téma 06:00–18:00, nem a rendszer sötét módja

Felhasználói elvárás: az „Auto” a rendszer témáját követi. A 6–18 óra szabály meglepetés. A súgó / Névjegy ezt nem magyarázza (a listázás igen).

**Opcionális:** Auto = `isSystemInDarkTheme()`, vagy a súgóban egy mondat.

### A3 — Végtelen `HorizontalPager`

A számológép ↔ fa lapozás `pageCount = Int.MAX_VALUE`. Működhet; TalkBack és „oldal X / Y” szempontjából furcsa. Nem Play-ügy.

### A4 — RTL

`supportsRtl="true"`, de csak en/hu van. Arab/héber locale-en az elrendezés tükröződhet, a matematikai sorrend nem. Alacsony kockázat a célpiacodon.

### A5 — versionCode 2 az első feltöltéshez

Első éles AAB-hoz a 1 is elég; a 2 nem hiba. Ha már volt belső teszt 1-es kóddal, a 2 helyes.

### A6 — Kulcstár

A `keystore.properties` és a `.jks` gitignore-olva van — helyes. A Play **Play App Signing**-ot vár. Az upload key elvesztése később zárolja a csomagnevet: a kulcs legyen biztonsági mentve, ne a gitben.

---

## Play Console — kitöltendő (kódból nem látszik)

Ezeket a recenzens a **űrlapokból** nézi. A kód alapján ez a helyes kitöltés:

| Űrlap | Javasolt válasz |
| --- | --- |
| Adatvédelmi szabályzat URL | `https://lkovari.github.io/KLHome/assets/bigfiles/treecalc-privacy-policy.html` — ellenőrizd, hogy 200-at ad és nem kér bejelentkezést |
| Data safety | Az alkalmazás **nem gyűjt** fejlesztői szerverre adatot. Nincs SDK. Ha Auto Backup be van kapcsolva, lásd K4 |
| Hirdetések | Nincs |
| Alkalmazáson belüli vásárlás | Nincs |
| Bejelentkezés / zárolt tartalom | Nincs |
| Designed for Families | **Ne** — a policy szerint nem gyerekalkalmazás |
| Célközönség | 18+ vagy általános, nem 13 év alatt |
| IARC / tartalmi besorolás | Számológép, nincs UGC, erőszak, reklám — jellemzően **Everyone** / 3+ |
| Pénzügy, egészség, hírek, kormányzat | Nem |
| Fotó/videó jogosultság | Nincs — a Photo and Video szabályzat nem érint |
| Előtérbeli szolgáltatás | Nincs |
| Kapcsolat | `laszlo.kovary@gmail.com` (a Névjegyen is ez van) |
| Store listing nyelvek | en + hu, **ugyanaz** a funkcióleírás |

Fejlesztői fiók: a Google **személyazonosság-ellenőrzést** kér. Ez a fiókra vonatkozik, nem az APK-ra.

---

## Összefoglaló súlyozás

| Szint | Darab | Feltöltés előtt |
| --- | ---: | --- |
| Kritikus | 4 | **Igen** — képernyőképek + Data safety/backup + valódi screenshotok |
| Magas | 6 | **Erősen ajánlott** — tablet/fekvő, splash a listázásban, 3 s indítás, a11y, release AAB teszt |
| Közepes | 7 | Első frissítésig belefér, de a Families pipa és a policy URL szinkron **most** |
| Alacsony | 6 | Később |

**Blokkoló a Console feltöltéshez:** K1–K2 (képernyőképek).  
**Blokkoló a policyhoz, ha rosszul töltöd ki:** K3 (félrevezető képek), K4 (Data safety ≠ policy), Families pipa C5.  
**Blokkoló a tabletes pre-launchhoz:** M2 (fekvő billentyűzet).

A motor, a jogosultságok, a `targetSdk 36` és a nyilvános privacy URL **jó alap** egy tiszta, egyszerű eszközalkalmazáshoz. A mostani kockázat nem a számolás, hanem a **listázási anyag** és a **nagy képernyős viselkedés**.
