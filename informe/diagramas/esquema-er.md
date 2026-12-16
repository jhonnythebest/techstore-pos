# Diagrama Entidad-Relación — TechStore POS (`db_techstore`)

Diagrama ER de las **11 tablas de dominio** (más la tabla técnica `flyway_schema_history`, que no se representa), generado desde el esquema real de MySQL 9.7 (columnas, PK/UK y las 11 claves foráneas).

- `esquema-er.mmd`: fuente Mermaid (pegar en https://mermaid.live o abrir esta página en VS Code con la extensión Markdown Preview Mermaid Support).
- Leyenda: `PK` clave primaria · `FK` clave foránea · `UK` índice único. `|o--o{` = relación opcional (FK nullable); `||--o{` / `||--|{` = obligatoria.

```mermaid
erDiagram
    rol {
        bigint id_rol PK
        varchar descripcion
        tinyint activo
        datetime fecha_registro
    }
    usuario {
        bigint id_usuario PK
        bigint id_rol FK
        varchar nombres
        varchar apellidos
        varchar correo
        varchar clave
        tinyint activo
        datetime fecha_registro
    }
    categoria {
        bigint id_categoria PK
        varchar descripcion
        tinyint activo
        datetime fecha_registro
    }
    cliente {
        bigint id_cliente PK
        varchar tipo_documento
        varchar numero_documento UK
        varchar nombre
        varchar direccion
        varchar telefono
        varchar email
        tinyint activo
        datetime fecha_registro
    }
    metodo_pago {
        bigint id_metodo_pago PK
        varchar descripcion
        tinyint activo
        datetime fecha_registro
    }
    comprobante_numero {
        bigint id PK
        varchar tipo_documento UK
        varchar serie
        bigint ultimo_numero
    }
    producto {
        bigint id_producto PK
        bigint id_categoria FK
        varchar codigo UK
        varchar nombre
        varchar descripcion
        decimal precio_compra
        decimal precio
        int stock
        int stock_minimo
        bigint version
        tinyint activo
        datetime fecha_registro
    }
    cierre_caja {
        bigint id_cierre PK
        bigint id_usuario FK
        varchar estado
        datetime fecha_apertura
        datetime fecha_cierre
        decimal monto_apertura
        decimal monto_esperado
        decimal monto_real
        decimal diferencia
        int total_ventas
        varchar observaciones
        datetime fecha_registro
    }
    venta {
        bigint id_venta PK
        bigint id_cliente FK
        bigint id_metodo_pago FK
        bigint id_usuario FK
        bigint id_cierre FK
        varchar tipo_documento
        varchar serie
        bigint numero
        decimal subtotal
        decimal igv
        decimal total
        decimal importe_recibido
        decimal importe_cambio
        tinyint activo
        datetime fecha_registro
    }
    detalle_venta {
        bigint id_detalle_venta PK
        bigint id_venta FK
        bigint id_producto FK
        int cantidad
        decimal precio_unidad
        decimal importe_total
        tinyint activo
        datetime fecha_registro
    }
    detalle_cierre_caja {
        bigint id_detalle_cierre PK
        bigint id_cierre FK
        bigint id_metodo_pago FK
        int cantidad_ventas
        decimal monto_esperado
        decimal monto_real
        datetime fecha_registro
    }

    rol ||--o{ usuario : "asigna (id_rol)"
    usuario ||--o{ cierre_caja : "abre turno (id_usuario)"
    usuario |o--o{ venta : "registra (id_usuario)"
    categoria |o--o{ producto : "clasifica (id_categoria)"
    cliente |o--o{ venta : "compra (id_cliente)"
    metodo_pago |o--o{ venta : "paga con (id_metodo_pago)"
    cierre_caja |o--o{ venta : "agrupa ventas (id_cierre)"
    venta ||--|{ detalle_venta : "contiene"
    producto ||--o{ detalle_venta : "vendido en"
    cierre_caja ||--o{ detalle_cierre_caja : "desglosa por metodo"
    metodo_pago ||--o{ detalle_cierre_caja : "por metodo de pago"
```

## Reglas de integridad que refleja el diagrama

- **Una venta pertenece a un turno de caja** (`venta.id_cierre → cierre_caja.id_cierre`); es la base del cálculo de cierre por turno y del desglose por método de pago (`detalle_cierre_caja`).
- **Una venta tiene 1..N líneas** (`detalle_venta`), cada una apunta a un producto con su precio histórico (`precio_unidad`, `importe_total`).
- **Una caja pertenece a un usuario** y un usuario solo puede tener una caja `ABIERTO` a la vez (regla de aplicación).
- **Unicidad**: `cliente.numero_documento` (V2), `producto.codigo` (V2), `comprobante_numero.tipo_documento`.
- Las FK `id_cliente`, `id_metodo_pago`, `id_usuario`, `id_cierre` de `venta` son opcionales en el esquema (las ventas históricas previas a la regla de turno pueden no tener `id_cierre`); toda venta nueva se registra con `id_cierre`.
