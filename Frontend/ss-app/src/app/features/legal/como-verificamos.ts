import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';

@Component({
  selector: 'app-como-verificamos',
  imports: [MatButtonModule, RouterLink],
  template: `
    <article class="verify-page">
      <a mat-stroked-button routerLink="/">Volver al directorio</a>
      <h1>¿Cómo verificamos?</h1>
      <p class="intro">
        Cada sello del perfil corresponde a una verificación real. No mostramos un sello
        genérico: explicamos qué comprobamos y cuándo.
      </p>

      <section id="mayor-edad">
        <h2>Mayor de edad verificado</h2>
        <p>
          Confirmamos que la persona tiene al menos 18 años mediante una estimación de edad
          con selfie o una verificación de documento. Guardamos solo el resultado y la fecha.
        </p>
      </section>

      <section id="identidad">
        <h2>Identidad verificada</h2>
        <p>
          El documento y la prueba de vida se procesan con nuestro proveedor de identidad.
          En nuestros servidores solo queda el veredicto, la referencia del proveedor y las
          fechas; no almacenamos tu documento ni tu selfie.
        </p>
      </section>

      <section id="fotos">
        <h2>Fotos verificadas</h2>
        <p>
          Nuestro equipo de moderación revisa las fotos del anuncio antes de publicarlas y
          marca como verificadas las que coinciden con la persona verificada.
        </p>
      </section>
    </article>
  `,
  styles: [
    `
      .verify-page {
        max-width: 860px;
        margin: 0 auto;
        padding: 40px 24px 64px;
        color: var(--text);
      }
      h1 {
        margin: 22px 0 12px;
      }
      h2 {
        margin: 28px 0 8px;
        font-size: 20px;
      }
      p {
        color: var(--gray);
        line-height: 1.8;
      }
      .intro {
        margin-bottom: 24px;
      }
      section {
        scroll-margin-top: 24px;
      }
    `,
  ],
})
export class ComoVerificamos {}
