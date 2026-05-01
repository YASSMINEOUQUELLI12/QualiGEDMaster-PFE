# Guide d'Installation - QualiGEDMaster Angular 20

## 📋 Prérequis

- Node.js 18+ installé
- npm ou yarn

## 🚀 Installation

### 1. Créer le projet Angular 20

```bash
# Installer Angular CLI globalement
npm install -g @angular/cli@latest

# Créer le nouveau projet
ng new qualigedmaster --routing --style=css --standalone
cd qualigedmaster
```

### 2. Structure des dossiers

Créez la structure suivante :

```
src/
├── app/
│   ├── components/
│   │   ├── welcome/
│   │   ├── login/
│   │   ├── register/
│   │   └── dashboard/
│   ├── app.component.ts
│   ├── app.component.html
│   ├── app.component.css
│   └── app.routes.ts
├── assets/
│   └── images/
│       ├── bg.jpg          <- Copiez votre image ici
│       ├── doc.jpg         <- Copiez votre image ici
│       └── logo.jpeg       <- Copiez votre image ici
└── styles.css
```

### 3. Copier les fichiers

1. **Copiez les images** dans `src/assets/images/`
2. **Remplacez** le contenu de `src/app/app.routes.ts` avec le fichier fourni
3. **Remplacez** le contenu de `src/app/app.component.ts` avec le fichier fourni
4. **Remplacez** le contenu de `src/app/app.component.html` avec le fichier fourni
5. **Remplacez** le contenu de `src/app/app.component.css` avec le fichier fourni
6. **Remplacez** le contenu de `src/styles.css` avec le fichier fourni

### 4. Créer les composants

#### Welcome Component (Page d'accueil)

Créez le dossier `src/app/components/welcome/` et ajoutez :
- `welcome.component.ts`
- `welcome.component.html`
- `welcome.component.css`

#### Login Component

Créez le dossier `src/app/components/login/` et ajoutez :
- `login.component.ts`
- `login.component.html`
- `login.component.css`

#### Register Component

Créez le dossier `src/app/components/register/` et ajoutez :
- `register.component.ts`
- `register.component.html`
- `register.component.css`

#### Dashboard Component (Tableau de bord)

Créez le dossier `src/app/components/dashboard/` et ajoutez :
- `dashboard.component.ts`
- `dashboard.component.html`
- `dashboard.component.css`

### 5. Configurer main.ts

Vérifiez que `src/main.ts` contient :

```typescript
import { bootstrapApplication } from '@angular/platform-browser';
import { provideRouter } from '@angular/router';
import { AppComponent } from './app/app.component';
import { routes } from './app/app.routes';

bootstrapApplication(AppComponent, {
  providers: [
    provideRouter(routes)
  ]
}).catch(err => console.error(err));
```

### 6. Lancer l'application

```bash
ng serve
```

Ouvrez votre navigateur à `http://localhost:4200`

## 🎨 Fonctionnalités

✅ **Page de bienvenue** - Landing page élégante avec présentation des fonctionnalités  
✅ **Dashboard complet** - Tableau de bord avec statistiques, documents et activité  
✅ **Design Glassmorphism** - Effet verre transparent moderne  
✅ **Palette Beige/Or/Marron** - Couleurs élégantes et professionnelles  
✅ **Routing Angular** - Navigation entre toutes les pages  
✅ **Formulaires réactifs** - Validation et gestion d'état  
✅ **KPIs & Statistiques** - Cartes de statistiques avec tendances  
✅ **Gestion documentaire** - Liste de documents avec statuts  
✅ **Timeline d'activité** - Suivi des actions récentes  
✅ **Images optimisées** - Logo, background et illustrations  
✅ **Animations fluides** - Transitions et effets visuels  
✅ **Responsive** - Compatible mobile et desktop  
✅ **Footer glassmorphism** - Copyright QualiGEDMaster 2024

## 📁 Fichiers fournis

1. `app.routes.ts` - Configuration du routing (welcome, login, register)
2. `app.component.ts` - Composant principal
3. `app.component.css` - Styles du layout global
4. `welcome.component.ts` - Logique de la page de bienvenue
5. `welcome.component.css` - Styles de la page de bienvenue
6. `login.component.ts` - Logique du login
7. `login.component.css` - Styles du login
8. `register.component.ts` - Logique de l'inscription
9. `register.component.css` - Styles de l'inscription
10. `styles.css` - Styles globaux
11. `HTML_TEMPLATES.md` - Templates HTML à copier (app, welcome, login, register)

## 🔧 Personnalisation

### Modifier les couleurs

Éditez les variables CSS dans les fichiers `.css` :
- Beige principal : `#F5EBD4`, `rgba(245, 235, 220, ...)`
- Or : `#B8860B`, `#DAA520`
- Marron : `#8B7355`, `#5D4E37`

### Ajouter des pages

1. Créez un nouveau composant : `ng generate component components/nom-page --standalone`
2. Ajoutez la route dans `app.routes.ts`

## ❓ Problèmes courants

### Les images ne s'affichent pas
- Vérifiez que les images sont dans `src/assets/images/`
- Vérifiez que les noms correspondent exactement : `bg.jpg`, `doc.jpg`, `logo.jpeg`

### Erreur de routing
- Assurez-vous que `provideRouter(routes)` est dans `main.ts`
- Vérifiez que tous les composants sont bien importés dans `app.routes.ts`

## 📞 Support

Pour toute question : contact@qualigedmaster.com
