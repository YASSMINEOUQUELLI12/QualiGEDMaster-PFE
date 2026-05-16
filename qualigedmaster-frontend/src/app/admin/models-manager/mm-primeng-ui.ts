import { ButtonModule } from 'primeng/button';
import { CheckboxModule } from 'primeng/checkbox';
import { InputNumberModule } from 'primeng/inputnumber';
import { InputTextModule } from 'primeng/inputtext';
import { SelectModule } from 'primeng/select';
import { TableModule } from 'primeng/table';
import { TextareaModule } from 'primeng/textarea';

/** Tables + actions + champs texte et nombre (sans liste déroulante). */
export const mmPrimeNgList = [ButtonModule, InputTextModule, InputNumberModule, TableModule];

/** Écrans liste avec filtres ou listes déroulantes dans la barre d’outils. */
export const mmPrimeNgListFilter = [...mmPrimeNgList, SelectModule];

/** Formulaires réactifs / template : texte, nombre, textarea, listes, cases. */
export const mmPrimeNgForm = [
  ButtonModule,
  InputTextModule,
  InputNumberModule,
  TextareaModule,
  SelectModule,
  CheckboxModule
];

/** Éditeur JSON (form designer) : bouton + textarea uniquement. */
export const mmPrimeNgJsonEditor = [ButtonModule, TextareaModule];
