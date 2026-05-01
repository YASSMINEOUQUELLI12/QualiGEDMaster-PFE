# Structure du Projet Angular 20 - QualiGEDMaster

## Installation

```bash
npm install -g @angular/cli@20
ng new qualigedmaster --routing --style=css --standalone
cd qualigedmaster
```

## Structure des fichiers à créer

```
src/
├── app/
│   ├── components/
│   │   ├── login/
│   │   │   ├── login.component.ts
│   │   │   ├── login.component.html
│   │   │   └── login.component.css
│   │   └── register/
│   │       ├── register.component.ts
│   │       ├── register.component.html
│   │       └── register.component.css
│   ├── app.component.ts
│   ├── app.component.html
│   ├── app.component.css
│   └── app.routes.ts
├── assets/
│   └── images/
│       ├── bg.jpg
│       ├── doc.jpg
│       └── logo.jpeg
└── styles.css
```

## Installation

1. Créez le projet : `ng new qualigedmaster --routing --style=css --standalone`
2. Copiez les images dans `src/assets/images/`
3. Créez les fichiers ci-dessous
4. Lancez : `ng serve`
