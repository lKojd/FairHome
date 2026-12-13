# FairHome – plánovač domácich povinností

## 1. Aký problém riešim?

Dvojice žijúce v spoločnej domácnosti nemajú vždy jasný prehľad o pravidelných povinnostiach a ich spravodlivom rozdelení.

## 2. Kto sú moji používatelia?

Dvaja partneri alebo spolubývajúci, ktorí používajú jednu spoločnú Android aplikáciu na telefóne alebo tablete. Každý má vlastný lokálny profil, bez prihlasovania.

## 3. Ako chcem problém vyriešiť? (MVP)

FairHome umožní založiť dva profily a zadať opakované domáce práce (napríklad vysávanie, upratovanie kuchyne, kúpeľne, vynášanie smetí či umývanie okien). Každá práca má názov, prvý termín, frekvenciu opakovania (denne, týždenne alebo mesačne) a náročnosť 1–5 bodov.

Aplikácia pri otvorení aktuálneho alebo budúceho mesiaca vytvorí a lokálne uloží mesačný rozpis, pridelí každé vykonanie jednej z dvoch osôb a pokúsi sa vyrovnať celkový súčet bodov **v rámci mesiaca**. Zobrazuje denné povinnosti podľa kalendárnych týždňov, umožňuje ich filtrovať podľa osoby, označiť ako splnené alebo toto označenie zrušiť. Obsahuje mesačný prehľad, stručnú históriu dokončených úloh a voliteľné lokálne pripomienky.

Aplikácia funguje offline na jednom zariadení. Plány a dokončenia sú uložené v miestnej databáze.

## 4. Čo nebude súčasťou MVP (non-goals) a prečo?

- **Účty, prihlasovanie, synchronizácia a cloud:** používa sa jedno spoločné zariadenie; server by zbytočne zvýšil náročnosť.
- **Viac než dvaja členovia domácnosti:** MVP rieši konkrétne potreby dvojice.
- **Ručné výmeny úloh a schvaľovanie:** základom je automatické prideľovanie.
- **Pokročilé grafy a gamifikácia:** cieľom je použiteľný rozpis, nie bodovacia súťaž.
- **Nákupy, výdavky, GPS a fotografie:** nie sú potrebné na plánovanie domácich prác.

## 5. Aké technológie potrebujem?

- **Android Studio a Gradle:** vývoj, zostavenie a testovanie.
- **Kotlin:** logika aplikácie a obrazovky.
- **Jetpack Compose + Material 3:** používateľské rozhranie.
- **Room (SQLite):** lokálna databáza profilov, šablón a termínov.
- **ViewModel:** správa stavu obrazoviek a používateľských akcií.
- **WorkManager a Android Notifications:** voliteľné pripomienky bez servera.
- **GitHub:** odovzdanie zdrojového kódu a dokumentácie.

**Rozsah:** natívna Android aplikácia v slovenčine, bez potreby internetu pri používaní. Pripojenie môže byť potrebné pri vývoji na stiahnutie knižníc.
