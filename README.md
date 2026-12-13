# FairHome

**FairHome** je mobilná aplikácia pre Android na plánovanie a spravodlivejšie rozdelenie pravidelných domácich povinností medzi **dvoch ľudí**. Funguje **offline na jednom zariadení**, bez registrácie a synchronizácie.

## Funkcie

- Dva lokálne profily s možnosťou úpravy mien.
- Vytváranie, úprava a deaktivovanie domácich úloh s náročnosťou **1–5 bodov**.
- Denné, týždenné a mesačné opakovanie úloh.
- Automatické vytváranie mesačného rozpisu a prideľovanie úloh s cieľom vyrovnať **mesačný súčet pridelených bodov**.
- Týždenný prehľad rozdelený podľa dní, s filtrovaním podľa osoby.
- Mesačný prehľad, evidencia dokončených úloh a história.
- Voliteľné lokálne notifikácie pripomínajúce nesplnené úlohy.
- Uchovávanie údajov v telefóne aj po zatvorení aplikácie.

## Technológie

- **Kotlin** a **Jetpack Compose (Material 3)** – aplikácia a jej rozhranie.
- **ViewModel (MVVM)** – správa stavu aplikácie.
- **Room (SQLite)** – lokálna databáza profilov, úloh a termínov.
- **WorkManager** – plánované pripomienky.
- **Android Studio a Gradle** – zostavenie a testovanie.

## Spustenie projektu

1. Stiahni alebo naklonuj repozitár do počítača.
2. V **Android Studiu** vyber **Open** a otvor koreňový priečinok projektu (obsahuje `settings.gradle.kts` a `gradlew.bat`).
3. Nechaj dokončiť **Gradle Sync**; pri prvom spustení sa môžu sťahovať knižnice a Android SDK.
4. Vyber Android emulátor alebo pripojené zariadenie.
5. V hornej lište vyber konfiguráciu **app** a klikni na **Run**.

Samotná aplikácia po nainštalovaní internetové pripojenie nepotrebuje. Internet môže byť potrebný počas nastavovania vývojového prostredia.

## Ako funguje plánovanie

Používateľ vytvorí opakované úlohy a určí ich bodovú náročnosť. Aplikácia vygeneruje konkrétne termíny v mesiaci a nové výskyty priraďuje osobe, ktorá má v danom mesiaci menej pridelených bodov. Pri rovnosti zohľadňuje posledné pridelenie rovnakej úlohy. Už uložený rozpis sa pri bežnom opätovnom otvorení náhodne nemení.

Bodové súčty sa nemusia presne rovnať; algoritmus nepreusporadúva spätne celý plán.

## Testovanie

V projekte sa nachádzajú inštrumentačné testy plánovača v:

`app/src/androidTest/java/com/example/fairhome/logic/ChorePlannerInstrumentedTest.kt`

**Overený výsledok (13. 12. 2026): 6 testov úspešných, 0 neúspešných** na Android emulátore, podľa výsledku z Android Studia. Testy pokrývajú vybrané scenáre opakovania, prideľovania a stability rozpisu; nepotvrdzujú úplné pokrytie aplikácie ani všetkých akceptačných kritérií.

Testy môžeš zopakovať: otvor `ChorePlannerInstrumentedTest.kt`, klikni na zelený trojuholník vedľa triedy a vyber **Run**. Alternatívne spusti inštrumentačné testy cez Gradle s pripojeným emulátorom.

## Dokumentácia

- [`project.md`](project.md) – pôvodné zadanie, cieľ a rozsah projektu.
- [`SPEC.md`](SPEC.md) – požiadavky a akceptačné kritériá.
- [`DESIGN.md`](DESIGN.md) – architektúra, dátový model a spôsob plánovania.

## Rozsah prvej verzie

FairHome podporuje presne dva profily na jednom Android zariadení. Neobsahuje používateľské účty, cloud, synchronizáciu medzi zariadeniami, nákupné zoznamy ani platené funkcie.

*Školský projekt k predmetu Vývoj mobilných aplikácií.*
