export interface LoginRequest {
  correo: string;
  clave: string;
}

export interface LoginResponse {
  token: string;
  tipo: string;
  idUsuario: number;
  nombres: string;
  apellidos: string;
  correo: string;
  rol: string | null;
}

export interface Categoria {
  idCategoria: number;
  descripcion: string;
  activo: boolean;
}
export interface CategoriaRequest {
  descripcion: string;
}

export interface Producto {
  idProducto: number;
  codigo: string;
  nombre: string;
  descripcion: string | null;
  precioCompra: number;
  precio: number;
  stock: number;
  stockMinimo: number;
  categoria: Categoria;
  activo: boolean;
}
export interface ProductoRequest {
  codigo: string;
  nombre: string;
  descripcion: string | null;
  precioCompra: number;
  precio: number;
  stock: number;
  stockMinimo: number;
  idCategoria: number;
}

export interface Cliente {
  idCliente: number;
  tipoDocumento: string;
  numeroDocumento: string;
  nombre: string;
  direccion: string | null;
  telefono: string | null;
  email: string | null;
  activo: boolean;
}
export interface ClienteRequest {
  tipoDocumento: string;
  numeroDocumento: string;
  nombre: string;
  direccion: string | null;
  telefono: string | null;
  email: string | null;
}

export interface MetodoPago {
  idMetodoPago: number;
  descripcion: string;
  activo: boolean;
}

export interface DetalleVenta {
  idDetalleVenta: number;
  producto: Producto;
  cantidad: number;
  precioUnidad: number;
  importeTotal: number;
}

export interface Venta {
  idVenta: number;
  serie: string;
  numero: number;
  usuario?: { idUsuario: number; nombres: string; apellidos: string; correo: string };
  cliente?: Cliente | null;
  metodoPago?: MetodoPago | null;
  tipoDocumento: string;
  subtotal: number;
  igv: number;
  total: number;
  importeRecibido: number;
  importeCambio: number;
  activo: boolean;
  fechaRegistro: string;
  detalleVentas: DetalleVenta[];
}

export interface VentaRequest {
  idCliente: number | null;
  idMetodoPago: number;
  tipoDocumento: string;
  importeRecibido: number;
  items: { idProducto: number; cantidad: number }[];
}

export interface DetalleCierreCaja {
  idDetalleCierre: number;
  metodoPago: MetodoPago;
  montoEsperado: number;
  montoReal: number;
  cantidadVentas: number;
}

export interface CierreCaja {
  idCierre: number;
  usuario?: { idUsuario: number; nombres: string; apellidos: string; correo: string };
  fechaApertura: string;
  fechaCierre: string | null;
  montoApertura: number;
  montoEsperado: number;
  montoReal: number;
  diferencia: number;
  totalVentas: number;
  observaciones: string | null;
  estado: 'ABIERTO' | 'CERRADO';
  detalles: DetalleCierreCaja[];
}

export interface EstadoCajaActual {
  abierta: boolean;
  cierre: CierreCaja | null;
  totalVentasTurno?: number;
  montoVentasTurno?: number;
  montoEsperadoActual?: number;
  desgloseMetodos?: { metodo: string; cantidad: number; monto: number }[];
}

export interface Rol {
  idRol: number;
  descripcion: string;
  activo: boolean;
}

export interface Usuario {
  idUsuario: number;
  nombres: string;
  apellidos: string;
  correo: string;
  rol: Rol | null;
  activo: boolean;
  fechaRegistro?: string;
}

export interface UsuarioRequest {
  nombres: string;
  apellidos: string;
  correo: string;
  clave?: string;
  idRol: number;
}

export interface DashboardResumen {
  totalCategorias: number;
  totalProductos: number;
  totalClientes: number;
  valorInventario: number;
  ventasHoy: number;
  ventasMes: number;
  totalVentas: number;
  totalProductosVendidos: number;
  productosStockBajo: Producto[];
  ventasRecientes: Venta[];
  topProductos: { nombre: string; cantidad: number }[];
  ventasPorDia: { labels: string[]; datos: number[] };
}

/** Respuesta paginada de Spring Data (GET /api/productos/page). */
export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
  first: boolean;
  last: boolean;
  numberOfElements: number;
}

/** Datos devueltos por el proxy RENIEC (GET /api/reniec/dni) para autocompletar clientes. */
export interface ReniecPersona {
  firstName: string;
  firstLastName: string;
  secondLastName: string;
  fullName: string;
  documentNumber: string;
}
