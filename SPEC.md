# FairHome – špecifikácia požiadaviek (SPEC)

## 1. Cieľ a používatelia

FairHome je offline Android aplikácia na plánovanie opakovaných domácich prác pre **dvoch** ľudí používajúcich **jedno** zariadenie. Úlohy sa rozdeľujú automaticky podľa bodovej náročnosti; hlavný cieľ je prehľadný **týždenný rozpis** vychádzajúci z uloženého **mesačného plánu**.

Obaja používatelia majú rovnaké oprávnenia. Nie je prihlasovanie ani administrátor. Prostredie je v slovenčine.

## 2. Funkčné požiadavky

| ID | Požiadavka |
|---|---|
| F01 | Pri prvom spustení nastaviť dva profily s menami; obom prideliť stabilné interné ID. |
| F02 | Umožniť premenu profilov bez straty existujúcich úloh a histórie. |
| F03 | Vytvárať šablóny domácich prác: neprázdny názov, náročnosť 1–5 bodov, prvý dátum a opakovanie denne / týždenne / mesačne. |
| F04 | Upravovať a deaktivovať šablóny; zmeny ovplyvňujú budúce nesplnené výskyty, dokončené záznamy sa zachovajú. |
| F05 | Z aktívnych šablón vytvárať konkrétne výskyty pre zvolený aktuálny alebo budúci kalendárny mesiac. |
| F06 | Každému novému výskytu priradiť práve jednu osobu a snažiť sa vyrovnať **súčet bodov pridelených výskytov za celý kalendárny mesiac**. |
| F07 | Pri rovnosti mesačných bodov uprednostniť osobu, ktorá rovnakú prácu nerobila pri poslednom výskyte; inak použiť stabilné rozhodnutie závislé od termínu a úlohy. |
| F08 | Existujúce výskyty pri bežnom opakovanom načítaní neprepisovať ani neduplikovať. |
| F09 | Zobrazovať zvolený kalendárny týždeň (pondelok–nedeľa), prepínať týždne a filtrovať podľa profilu. |
| F10 | Zobrazovať zvolený kalendárny mesiac, jeho termíny, pridelené body oboch osôb a počet dokončených výskytov. |
| F11 | Označiť výskyt ako splnený, uložiť čas dokončenia a umožniť zrušenie označenia. |
| F12 | Zachovať nesplnené výskyty po termíne v údajoch; ďalšie opakovania vznikajú nezávisle od dokončenia starších. |
| F13 | V mesačnej obrazovke zobraziť stručnú históriu posledných dokončených úloh. |
| F14 | Zapínať/vypínať voliteľné lokálne pripomienky dnešných nesplnených úloh. |
| F15 | Uchovávať profily, šablóny, výskyty a dokončenia lokálne aj po reštarte; bežná práca bez internetu. |

## 3. Presné pravidlá plánovania

1. **Frekvencie:** denná úloha každý deň od prvého termínu; týždenná každých sedem dní; mesačná v deň mesiaca podľa prvého termínu, alebo v posledný deň kratšieho mesiaca (napríklad 31. január → 28./29. február).
2. **Generovanie:** aplikácia plánuje zvolený súčasný alebo budúci mesiac pri načítaní príslušného prehľadu. Staré mesiace spätne automaticky nedopĺňa.
3. **Poradie:** nové kandidátne výskyty sa spracúvajú podľa dátumu, v rovnaký deň od vyššej bodovej náročnosti a potom podľa ID šablóny.
4. **Férovosť:** pre každý nový výskyt sa porovnajú už pridelené body oboch osôb **od prvého po posledný deň príslušného mesiaca**; úloha ide osobe s nižším súčtom. Rozdiel nemusí byť nulový a nie je garantovaný ani rovnaký počet úloh.
5. **Rovnosť:** ak majú rovnaký súčet bodov, dostane prednosť druhá osoba oproti poslednému vykonávateľovi tej istej práce; ak neexistuje predchádzajúci vykonávateľ, rozhodne deterministické pravidlo podľa mesiaca, ID úlohy a dňa.
6. **Stabilita:** uložené priradenie sa nezmení pri prepnutí obrazoviek či reštarte. Pridanie novej šablóny samo osebe nepresúva staré priradenia. Úprava alebo deaktivácia šablóny môže odstrániť jej budúce **nesplnené** výskyty, ktoré sa pri ďalšom plánovaní môžu znovu vytvoriť.
7. **História:** minulé a dokončené výskyty sa pri bežnej úprave šablóny nemažú. Zmena mena osoby mení zobrazený text, nie internú identitu.
8. **Pripomienky:** používa sa periodická práca približne okolo 9:00; konkrétny čas nie je zaručený a na novších Androidoch je potrebné povolenie na notifikácie.

## 4. Akceptačné kritériá (Given / When / Then)

Nižšie sú **požadované výsledky**. Ich uvedenie neznamená, že už bol vykonaný automatický test.

| ID | Given (predpoklad) | When (akcia) | Then (očakávanie) | Overenie |
|---|---|---|---|---|
| AC01 | Čistá inštalácia bez profilov | Zadajú sa dve neprázdne mená | Vzniknú dva lokálne profily | UI |
| AC02 | Existujú profily aj úlohy | Premenuje sa profil | Úlohy a história ostanú priradené tomu istému profilu | UI / DB |
| AC03 | Otvorená správa úloh | Pridá sa názov, dátum, frekvencia a body 1–5 | Šablóna sa uloží | UI / DB |
| AC04 | Otvorený formulár úlohy | Názov je prázdny alebo body nie sú v rozsahu 1–5 | Neplatná úloha sa neuloží | UI |
| AC05 | Existuje aktívna šablóna | Zmení sa jej názov, body alebo frekvencia | Budúce nesplnené výskyty sa plánujú podľa nových údajov; dokončené ostanú | UI / DB |
| AC06 | Existuje šablóna | Deaktivuje sa | Nevznikajú jej ďalšie termíny; dokončená história zostane | UI / DB |
| AC07 | Existujú aktívne šablóny | Otvorí sa budúci mesiac | Každý nový výskyt má deň, body a jednu osobu | Test logiky / DB |
| AC08 | Dve osoby majú v mesiaci rôzne bodové súčty | Generuje sa ďalší výskyt | Priradí sa osobe s nižším **mesačným** súčtom | Test plánovača |
| AC09 | Mesačné body sú rovnaké a úloha už mala vykonávateľa | Generuje sa jej ďalší výskyt | Pri rovnosti dostane prednosť druhá osoba | Test plánovača |
| AC10 | Výskyty už existujú | Plán sa znovu načíta a aplikácia reštartuje | Nie sú duplicity ani zmena existujúcich pridelení | DB / UI |
| AC11 | Existujú úlohy vo viacerých týždňoch | Prepne sa týždeň | Zobrazí sa správny interval pondelok–nedeľa | UI |
| AC12 | Úlohy sú pridelené obom osobám | Zapne sa filter jednej osoby | Zobrazia sa iba jej úlohy; „Všetci“ zobrazí všetky | UI |
| AC13 | Je vytvorený mesačný plán | Otvorí sa karta Mesiac | Zobrazia sa denné úlohy, mesačné body a počet splnených | UI |
| AC14 | Výskyt je nesplnený | Označí sa ako hotový | Uloží sa `completedAt` a zmení sa stav | UI / DB |
| AC15 | Výskyt je splnený | Označenie sa zruší | `completedAt` je prázdny a stav je nesplnený | UI / DB |
| AC16 | Nesplnená úloha je po termíne | Otvorí sa týždeň s jej dátumom | Úloha zostane nesplnená a evidovaná | UI / DB |
| AC17 | Úloha sa opakuje denne / týždenne / mesačne | Generuje sa plán na viac mesiacov | Termíny zodpovedajú frekvencii, vrátane kratšieho februára | Test plánovača |
| AC18 | Existujú splnené výskyty | Otvorí sa Mesiac | Zobrazí sa stručná história posledných dokončení | UI |
| AC19 | Povolené pripomienky a existujú dnešné nesplnené úlohy | Spustí sa plánovaná práca | Pri systémovom povolení sa vytvorí lokálna notifikácia | Manuálne / zariadenie |
| AC20 | Úlohy a profily sú uložené | Aplikácia sa ukončí a znovu otvorí offline | Údaje a dokončenia zostanú, základné funkcie pracujú bez siete | UI / offline |

## 5. Obmedzenia a non-goals

- Android, slovenské rozhranie, jedno zariadenie a presne dva profily.
- Bez registrácie, synchronizácie, cloudu, servera a internetových funkcií.
- Bez viacčlenných domácností, manuálnych výmen, schvaľovania, odmien, nákupných zoznamov, platieb, GPS a fotografií.
- Body vyjadrujú **náročnosť pridelených prác**, nie odpracovaný čas; presná rovnosť nie je garantovaná.
- Notifikácie závisia od Androidu, povolení a úsporných režimov.

## 6. Stav overenia a odovzdanie

Tento dokument stanovuje očakávané správanie a testy. Z predchádzajúcich manuálnych skúšok bolo hlásené fungovanie týždenného a mesačného prehľadu; **úplná sada automatických testov ani všetky hraničné prípady zatiaľ neboli preukázané**. Pred odovzdaním sa majú zaznamenať výsledky AC01–AC20 (PASS/FAIL/NETESTOVANÉ) a skontrolovať úspešné zostavenie aktuálneho projektu.
