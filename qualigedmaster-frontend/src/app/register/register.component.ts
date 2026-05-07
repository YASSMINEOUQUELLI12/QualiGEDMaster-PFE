import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../services/auth.service';

@Component({
  selector: 'app-register',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './register.component.html',
  styleUrls: ['./register.component.css']
})
export class RegisterComponent {
  lastName: string = '';
  firstName: string = '';
  email: string = '';
  password: string = '';
  confirmPassword: string = '';
  username: string = '';
  phone: string = '';
  department: string = '';
  jobTitle: string = '';
  termsAccepted: boolean = false;
  errorMessage: string = '';
  showPassword: boolean = false;
  showConfirmPassword: boolean = false;
  isLoading: boolean = false;

  constructor(
    private router: Router,
    private authService: AuthService
  ) {}

  onSubmit() {
    if (this.password !== this.confirmPassword) {
      this.errorMessage = 'Les mots de passe ne correspondent pas';
      return;
    }

    if (!this.termsAccepted) {
      this.errorMessage = 'Veuillez accepter les conditions d\'utilisation';
      return;
    }

    this.isLoading = true;
    this.errorMessage = '';

    const registerData = {
      firstName: this.firstName,
      lastName: this.lastName,
      email: this.email,
      password: this.password,
      username: this.username,
      phone: this.phone,
      department: this.department,
      jobTitle: this.jobTitle
    };

    console.log('Sending register request:', registerData);

    this.authService.register(registerData).subscribe({
      next: (response) => {
        console.log('Register success!', response);
        this.isLoading = false;
        // Show success message about pending approval
        this.router.navigate(['/login'], {
          queryParams: {
            message: 'Votre inscription a été enregistrée. Veuillez attendre l\'approbation de l\'administrateur avant de vous connecter.'
          }
        });
      },
      error: (error) => {
        console.error('Register error:', error);
        this.isLoading = false;
        this.errorMessage = error.error?.message || 'Erreur lors de l\'inscription. Veuillez réessayer.';
      }
    });
  }

  togglePassword() {
    this.showPassword = !this.showPassword;
  }

  toggleConfirmPassword() {
    this.showConfirmPassword = !this.showConfirmPassword;
  }
}
