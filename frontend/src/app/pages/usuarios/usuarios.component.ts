import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { mensajeError } from '../../core/api-error';
import { Rol, Usuario } from '../../core/models';
import { UsuarioService } from '../../core/usuario.service';
import { ConfirmService } from '../../shared/confirm-modal/confirm-modal.service';

@Component({
  selector: 'app-usuarios',
  imports: [ReactiveFormsModule],
  templateUrl: './usuarios.component.html',
})
export class UsuariosComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(UsuarioService);
  private readonly confirm = inject(ConfirmService);

  readonly usuarios = signal<Usuario[]>([]);
  readonly roles = signal<Rol[]>([]);
  readonly editandoId = signal<number | null>(null);
  readonly mostrarForm = signal(false);
  readonly cargando = signal(true);
  readonly error = signal('');
  readonly exito = signal('');

  readonly form = this.fb.nonNullable.group({
    nombres: ['', Validators.required],
    apellidos: ['', Validators.required],
    correo: ['', [Validators.required, Validators.email]],
    clave: [''],
    idRol: [0, Validators.min(1)],
  });

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);
    forkJoin({
      usuarios: this.api.listar(),
      roles: this.api.listarRoles(),
    }).subscribe({
      next: (res) => {
        this.usuarios.set(res.usuarios);
        this.roles.set(res.roles);
        this.cargando.set(false);
      },
      error: (err) => {
        this.error.set(mensajeError(err));
        this.cargando.set(false);
      },
    });
  }

  nuevo(): void {
    this.editandoId.set(null);
    this.form.reset({
      nombres: '',
      apellidos: '',
      correo: '',
      clave: '',
      idRol: this.roles()[0]?.idRol ?? 0,
    });
    this.mostrarForm.set(true);
    this.error.set('');
    this.exito.set('');
  }

  editar(u: Usuario): void {
    this.editandoId.set(u.idUsuario);
    this.error.set('');
    this.api.obtener(u.idUsuario).subscribe({
      next: (actual) => {
        this.form.reset({
          nombres: actual.nombres,
          apellidos: actual.apellidos,
          correo: actual.correo,
          clave: '',
          idRol: actual.rol?.idRol ?? 0,
        });
        this.mostrarForm.set(true);
        this.exito.set('');
      },
      error: (err) => this.error.set(mensajeError(err)),
    });
  }

  guardar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const id = this.editandoId();
    const raw = this.form.getRawValue();
    const body = { ...raw, idRol: Number(raw.idRol) };
    const req = id ? this.api.actualizar(id, body) : this.api.crear(body);
    req.subscribe({
      next: () => {
        this.mostrarForm.set(false);
        this.exito.set(id ? 'Usuario actualizado.' : 'Usuario creado.');
        this.cargar();
      },
      error: (err) => this.error.set(mensajeError(err)),
    });
  }

  desactivar(u: Usuario): void {
    this.confirm
      .confirmar({
        titulo: 'Desactivar usuario',
        mensaje: `¿Desactivar al usuario ${u.nombres} ${u.apellidos}?`,
        textoConfirmar: 'Desactivar',
        peligro: true,
      })
      .then((confirmado) => {
        if (!confirmado) {
          return;
        }
        this.api.eliminar(u.idUsuario).subscribe({
          next: () => {
            this.exito.set('Usuario desactivado.');
            this.cargar();
          },
          error: (err) => this.error.set(mensajeError(err)),
        });
      });
  }
}
