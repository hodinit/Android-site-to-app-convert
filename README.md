# Documentatie aplicatie conversie site in app

Aplicatia are o complexitate redusa, doar converteste un site in mobile app, iar la final pentru a adauga putina complexitate am scos reclamele care apar by default pe site. \

![main](<Screenshot 2026-12-28 145318.png>)

## Structura

In fisierul build.gradle.kts sunt setarile de baza ale proiectului si librariile folosite. Acolo sunt setate versiunile actuale pentru Android si Google Play, iar libraria swiperefreshlayout a fost adaugata ca sa mearga gestul de tras in jos pentru refresh. AndroidManifest.xml are permisiunea de internet ca sa poata intra pe net. Are si setarea configChanges pe MainActivity, ceea ce opreste aplicatia din a reincarca site-ul cand rotesti ecranul.

![rotate](<Screenshot 2026-12-28 145500.png>)


In activity_main.xml e aranjat ecranul si cum arata aplicatia. Contine SwipeRefreshLayout care tine WebView si prinde gestul de refresh. Contine WebView care este fereastra in care se vede efectiv site-ul. Contine ProgressBar care este linia subtire de sus ce arata cat s-a incarcat pagina. Contine si errorLayout care este un ecran simplu cu mesaj si buton de Retry, ascuns in mod normal si aratat doar daca pica netul. MainActivity.kt seteaza modul edge to edge si adauga padding automat ca site-ul sa nu fie acoperit de ceas, baterie, notch sau tastatura.

![second](<Screenshot 2026-12-28 150632.png>)

Stie-ul este setat in MainActivity.kt cu cele doua linii de sus, homeUrl si allowedHost, care contin adresa site-ului.

## Blocarea reclamelor

In cod am adaugat o lista scurta de domenii de reclame numita blockedHosts si metoda shouldInterceptRequest care prinde cererile catre acele domenii si le intoarce un raspuns gol, ca sa nu se mai descarce. In plus, in shouldOverrideUrlLoading, daca dai din greseala click pe un link de reclama din lista aia, nu te mai scoate afara in Chrome. 


