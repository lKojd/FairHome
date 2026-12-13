# FairHome – technický návrh (DESIGN)

## 1. Účel, stav a rozsah

Tento dokument vysvetľuje realizáciu funkcií z `SPEC.md` pre **FairHome 2.0**, natívnu offline Android aplikáciu pre dve osoby na jednom zariadení. Popis technického návrhu vychádza z dostupných zdrojových súborov FairHome 2.0; nie je to potvrdenie, že každý scenár bol otestovaný na počítači používateľa.

**Záväzné pravidlo prideľovania:** spravodlivosť sa posudzuje podľa súčtu pridelených bodov **v rámci celého kalendárneho mesiaca**, nie týždňa. Týždeň predstavuje zobrazenie časti mesačného plánu. Rovnaké pravidlo platí v `project.md`, `SPEC.md` a v `ChorePlanner.kt` z dostupného balíka FairHome 2.0.

## 2. Technológie a architektúra

| Vrstva | Technológia / súbor | Zodpovednosť |
|---|---|---|
| UI | Kotlin, Jetpack Compose, Material 3, `MainActivity.kt` | Obrazovky, formuláre, navigácia, označovanie splnenia |
| Stav aplikácie | `FairHomeViewModel.kt` (`AndroidViewModel`) | Stav týždňa a mesiaca, používateľské akcie, obnovenie údajov |
| Plánovanie | `logic/ChorePlanner.kt` | Generovanie termínov a prideľovanie podľa bodov |
| Ukladanie | Room + SQLite, súbory v `data/` | Dva profily, šablóny úloh, konkrétne výskyty |
| Pozadie | `reminders/ReminderWorker.kt`, WorkManager | Voliteľné denné súhrnné notifikácie |
| Vývoj | Android Studio + Gradle | Zostavenie, emulátor, testy |

Tok dát: **Compose UI → ViewModel → DAO / plánovač → Room DB**. Databázové operácie vykonáva ViewModel na samostatnom jednovláknovom executore; Compose číta aktualizovaný stav.

## 3. Štruktúra zdrojového kódu

```text
app/src/main/java/com/example/fairhome/
├── MainActivity.kt
├── FairHomeViewModel.kt
├── data/
│   ├── Person.java
│   ├── Chore.java
│   ├── Occurrence.java
│   ├── FairHomeDao.java
│   └── FairHomeDatabase.java
├── logic/
│   └── ChorePlanner.kt
└── reminders/
    └── ReminderWorker.kt  # obsahuje aj objekt ReminderScheduler
```

Konfigurácia modulu: `app/build.gradle.kts`; povolenia a aktivita: `app/src/main/AndroidManifest.xml`. Aplikácia nepoužíva backend ani API.

## 4. Dátový model

| Room tabuľka | Polia | Význam |
|---|---|---|
| `people` (`Person`) | `id: int`, `name: String` | Presne dva profily s ID 1 a 2 |
| `chores` (`Chore`) | `id: long`, `title: String`, `points: int`, `firstDate: long`, `recurrence: String`, `active: boolean` | Šablóna opakujúcej sa úlohy |
| `occurrences` (`Occurrence`) | `id: long`, `choreId: long`, `dueDate: long`, `personId: int`, `points: int`, `title: String`, `completedAt: Long?` | Jednotlivé termíny; `completedAt == null` = nesplnené |

Dátumy `firstDate` a `dueDate` sú čísla dní od epochy (`LocalDate.toEpochDay()`); `completedAt` je Unix čas v milisekundách. Výskyt uchováva vlastný názov a body, aby staré splnenia zostali čitateľné po zmene šablóny. Jedinečný index `(choreId, dueDate)` zabraňuje duplicitnému uloženiu rovnakej šablóny v rovnaký deň.

Pri odstránení šablóny sa nastaví `active = false`. Upravená alebo deaktivovaná šablóna stratí budúce **nesplnené** výskyty od aktuálneho dňa; historické alebo dokončené výskyty zostávajú.

## 5. Obrazovky a interakcie

1. **Prvé spustenie:** obrazovka s nastavením dvoch mien (ak v databáze nie sú dva profily).
2. **Týždeň:** pondelok až nedeľa, navigácia medzi týždňami, filter Všetci/Osoba 1/Osoba 2 a dokončenie výskytov.
3. **Úlohy:** zoznam aktívnych šablón, formulár vytvorenia a úpravy (názov, body, prvý termín, opakovanie), deaktivácia.
4. **Mesiac:** prepínanie mesiacov, výpis výskytov po dňoch, súčet mesačných bodov osôb, počet splnených; v spodnej časti **posledných 12** dokončených úloh z načítanej histórie.
5. **Nastavenia:** úprava mien, zapnutie/vypnutie denných pripomienok a informácia o offline používaní.

Neexistuje samostatná karta História. Výpis histórie je súčasťou karty Mesiac.

## 6. Algoritmus plánovania (autoritatívny opis dostupného kódu)

### 6.1 Výskyty v mesiaci

`ChorePlanner.plan(db, month: YearMonth)` spracúva aktívne šablóny. Vypočíta termíny od prvého dátumu do konca zvoleného mesiaca:

- `DAILY`: každý deň;
- `WEEKLY`: každých 7 dní;
- `MONTHLY`: deň podľa prvého dátumu, prípadne posledný deň kratšieho mesiaca.

Kandidáti sa zoradia podľa dátumu vzostupne, pri rovnakom dni podľa náročnosti zostupne a napokon podľa ID šablóny. Ak už existuje výskyt `(choreId, dueDate)`, preskočí sa a jeho vykonávateľ sa nemení.

### 6.2 Pridelenie výskytu

Pre každý **nový** výskyt sa cez `dao.weeklyPoints(personId, startOfMonth, endOfMonth)` spočíta súčet pridelených bodov v **celom zvolenom mesiaci**. Názov metódy `weeklyPoints` je historický; rozhodujú jej parametre `startOfMonth` a `endOfMonth`.

- Ak má osoba 1 menej bodov, dostane úlohu ona; analogicky osoba 2.
- Pri rovnosti sa zistí posledný vykonávateľ rovnakej šablóny; prednosť má druhá osoba.
- Ak posledný vykonávateľ neexistuje, použije sa deterministický `tieBreaker` zo zvoleného mesiaca, ID úlohy a dňa.

Výskyt sa uloží s ID osoby, termínom, názvom a bodmi. Algoritmus sa snaží o vyváženie, ale **neoptimalizuje celý mesiac spätne** a negarantuje presne rovnaké body ani automatické presuny starších priradení. Náhodné prehadzovanie existujúceho plánu nie je súčasťou aktuálnej verzie.

### 6.3 Kedy sa plán vytvára

`FairHomeViewModel.load()` plánuje aktuálny mesiac. Pri prezeraní týždňa alebo mesiaca plánuje aj dotknuté **aktuálne či budúce** mesiace. Už uplynulé mesiace sa spätne automaticky nedopĺňajú.

Pri jednorazovom prechode z pôvodnej verzie na mesačné plánovanie sa odstránia nesplnené výskyty od dneška a nové sa vygenerujú. Dokončené a minulé termíny majú zostať zachované. Pri bežných ďalších spusteniach sa tento prechod neopakuje.

**Pozor:** ak je dnes v strede mesiaca, môže sa plán vytvárať spolu s už uloženými výskytmi. Preto sú kritické testy stability, neduplikovania a zachovania dokončenej histórie.

## 7. Pripomienky

`ReminderScheduler` ukladá voľbu zapnutia do `SharedPreferences` a pri zapnutí plánuje periodický `ReminderWorker` vo WorkManageri s počiatočným odkladom približne do 9:00. Worker nájde **nesplnené výskyty s dnešným termínom** a vytvorí jednu súhrnnú notifikáciu. Na Androide 13+ vyžaduje `POST_NOTIFICATIONS`. Čas je orientačný, nie garantovaný. Bez povolenia na notifikácie základné funkcie fungujú.

## 8. Implementačné kroky v odporúčanom poradí

Nasledujúce kroky sú mapou realizácie a kontroly. Existujúci kód už poskytuje základ krokov 1–9, ale jeho úplná testovanosť nie je potvrdená.

| Krok | Súbory / moduly | Výstup | Test |
|---|---|---|---|
| 1 | Android projekt, Gradle | Spustiteľná Compose aplikácia | `assembleDebug` |
| 2 | `data/Person`, `Chore`, `Occurrence`, DAO, Database | Lokálne uloženie | Room test |
| 3 | `MainActivity`, ViewModel | Dva profily a úprava mien | AC01–02 |
| 4 | formulár úloh, ViewModel, DAO | CRUD/deaktivácia šablón a validácia | AC03–06 |
| 5 | `ChorePlanner.dates()` | Denné, týždenné a mesačné termíny | AC07, AC17 |
| 6 | `ChorePlanner.plan()` | Mesačné prideľovanie podľa bodov | AC08–10 |
| 7 | `WeekTab`, ViewModel | Týždenný rozpis a filter | AC11–12, AC14–16 |
| 8 | `MonthTab`, ViewModel | Mesačný rozpis a história | AC13, AC18 |
| 9 | `ReminderWorker`, Manifest | Voliteľné notifikácie | AC19 |
| 10 | všetky moduly + dokumentácia | Testy, offline overenie, výsledky, GitHub | AC01–20 + build |

## 9. Testovacia stratégia

**Automatizované testy (treba ich vytvoriť/spustiť):**

- Room: uloženie/načítanie, jedinečnosť `(choreId, dueDate)`, dokončenie a spätné otvorenie, úprava/deaktivácia bez straty dokončených výskytov (AC02, AC05–06, AC10, AC14–15, AC20).
- Plánovanie: denná frekvencia, 7-dňová frekvencia, 31. január → posledný februárový deň, viacero termínov v mesiaci, nulové duplicity (AC07, AC10, AC17).
- Prideľovanie: pevná sada úloh, pri ktorej sa overuje osoba s nižším **mesačným** počtom bodov, rozhodovanie pri rovnosti a nemennosť existujúcich výskytov (AC08–10).

**Manuálne/UI testy:** nastavenie profilov, vytvorenie a úprava úloh, prepínanie týždňov a mesiacov, filter, dokončenie a odznačenie, história, reštart, režim bez siete, udelenie/odmietnutie povolenia na notifikácie (AC01–06, AC11–16, AC18–20).

Príkazy z koreňového priečinka projektu (Windows):

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat connectedDebugAndroidTest
.\gradlew.bat assembleDebug
```

`connectedDebugAndroidTest` potrebuje spustený emulátor alebo pripojené zariadenie. Časť plánovacej logiky dnes používa Room priamo; pre jednoduché izolované jednotkové testy môže byť potrebné oddeliť výpočty od databázového prístupu. **Tento dokument netvrdí, že tieto príkazy už úspešne prebehli.**

## 10. Riziká a obmedzenia

1. **Nedokonalá rovnosť bodov:** jednoduchý priebežný greedy algoritmus mesačný rozdiel iba minimalizuje lokálne; presná rovnosť nie je garantovaná.
2. **Poradie generovania:** doplnenie novej šablóny môže ovplyvniť iba nové termíny; existujúce pridelenia sa nemenia. Výsledok môže byť menej vyrovnaný než pri plánovaní úplne od začiatku.
3. **Úpravy šablón:** budúce nesplnené termíny sa mažú a znovu vytvárajú; treba overiť hranicu dnešného dňa a zachovanie histórie.
4. **Jednorazová migrácia starého plánovania:** pri prvom spustení verzie 2 sa môžu preplánovať nesplnené budúce úlohy. Záloha pri vývoji je vhodná.
5. **Omeškané úlohy:** zostávajú v databáze, ale týždenná karta zobrazuje iba vybraný týždeň; neukazuje automaticky všetky staršie omeškané úlohy naraz.
6. **Pripomienky:** Android môže notifikáciu oneskoriť alebo blokovať; nie je to presný alarm.
7. **Stav testovania:** hlásené úspešné manuálne spustenie nie je náhradou automatických testov ani dôkazom všetkých hraničných scenárov.

## 11. Mimo rozsahu

Prihlasovanie, cloud, synchronizácia, backend, viacerí než dvaja členovia domácnosti, manuálne výmeny úloh, gamifikácia, nákupy, platby, GPS a fotografie.

## 12. Podmienky odovzdania

- Projekt musí prejsť zostavením a spustiť sa na emulátore alebo Android zariadení.
- Testy AC01–AC20 budú mať zaznamenané reálne výsledky, aj keď niektoré budú manuálne.
- GitHub bude obsahovať `project.md`, `SPEC.md`, `DESIGN.md`, Android zdrojový kód, `README.md`, primeraný `.gitignore` a potrebné Gradle súbory.
- Dokumenty nesmú zamieňať **mesačné prideľovanie** s **týždenným zobrazením**.
