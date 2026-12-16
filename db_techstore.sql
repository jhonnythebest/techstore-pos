CREATE DATABASE  IF NOT EXISTS `db_techstore` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;
USE `db_techstore`;
-- MySQL dump 10.13  Distrib 8.0.46, for Win64 (x86_64)
--
-- Host: 127.0.0.1    Database: db_techstore
-- ------------------------------------------------------
-- Server version	8.0.46

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Table structure for table `categoria`
--

DROP TABLE IF EXISTS `categoria`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `categoria` (
  `id_categoria` bigint NOT NULL AUTO_INCREMENT,
  `activo` tinyint(1) DEFAULT '1',
  `descripcion` varchar(100) DEFAULT NULL,
  `fecha_registro` datetime(6) DEFAULT NULL,
  PRIMARY KEY (`id_categoria`)
) ENGINE=InnoDB AUTO_INCREMENT=18 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `categoria`
--

LOCK TABLES `categoria` WRITE;
/*!40000 ALTER TABLE `categoria` DISABLE KEYS */;
INSERT INTO `categoria` VALUES (2,1,'Laptops Gaming','2026-06-22 22:31:22.872337'),(4,1,'Monitores','2026-06-20 07:44:34.311572'),(8,1,'Teclados','2026-06-20 08:59:21.063899'),(10,1,'PC Escritorio','2026-06-20 09:33:48.339879'),(16,1,'Periféricos','2026-06-21 06:58:20.029348');
/*!40000 ALTER TABLE `categoria` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `cierre_caja`
--

DROP TABLE IF EXISTS `cierre_caja`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `cierre_caja` (
  `id_cierre` bigint NOT NULL AUTO_INCREMENT,
  `diferencia` decimal(18,2) DEFAULT NULL,
  `estado` varchar(20) DEFAULT NULL,
  `fecha_apertura` datetime(6) DEFAULT NULL,
  `fecha_cierre` datetime(6) DEFAULT NULL,
  `fecha_registro` datetime(6) DEFAULT NULL,
  `monto_apertura` decimal(18,2) DEFAULT NULL,
  `monto_esperado` decimal(18,2) DEFAULT NULL,
  `monto_real` decimal(18,2) DEFAULT NULL,
  `observaciones` varchar(300) DEFAULT NULL,
  `total_ventas` int DEFAULT NULL,
  `id_usuario` bigint DEFAULT NULL,
  PRIMARY KEY (`id_cierre`),
  KEY `FKj8cveswikmlym19h190ql7gh6` (`id_usuario`),
  CONSTRAINT `FKj8cveswikmlym19h190ql7gh6` FOREIGN KEY (`id_usuario`) REFERENCES `usuario` (`id_usuario`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `cierre_caja`
--

LOCK TABLES `cierre_caja` WRITE;
/*!40000 ALTER TABLE `cierre_caja` DISABLE KEYS */;
/*!40000 ALTER TABLE `cierre_caja` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `cliente`
--

DROP TABLE IF EXISTS `cliente`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `cliente` (
  `id_cliente` bigint NOT NULL AUTO_INCREMENT,
  `activo` tinyint(1) DEFAULT '1',
  `direccion` varchar(100) DEFAULT NULL,
  `email` varchar(100) DEFAULT NULL,
  `fecha_registro` datetime(6) DEFAULT NULL,
  `nombre` varchar(100) DEFAULT NULL,
  `numero_documento` varchar(50) DEFAULT NULL,
  `telefono` varchar(50) DEFAULT NULL,
  `tipo_documento` varchar(50) DEFAULT NULL,
  PRIMARY KEY (`id_cliente`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `cliente`
--

LOCK TABLES `cliente` WRITE;
/*!40000 ALTER TABLE `cliente` DISABLE KEYS */;
INSERT INTO `cliente` VALUES (1,1,'Av. Mariano Lino Urquieta 245, Ilo','juan.perez@gmail.com','2026-06-22 22:31:52.525885','Juan Carlos Pérez Quispe','74859631','987654321','DNI'),(2,0,'Jr. Casuarinas s/n ','juanr@gmail.com','2026-06-21 21:20:03.719032','Juan Romero Ascarza','12345678','987654321','DNI'),(3,1,'Calle Ayacucho 320, Arequipa','maria.lopez@gmail.com','2026-06-21 21:25:29.797375','María López Torres','46278195','963258742','DNI'),(4,1,'Av. Ejército 1450, Arequipa','contacto@comercialandina.pe','2026-06-21 21:26:34.116234','Comercial Andina SAC','20598765432','954321678','RUC'),(5,0,'Urb. La Merced Mz B Lt 8','diego.rv@gmail.com','2026-06-21 21:27:30.764560','Diego Ramos Vargas','71458963','998741236','DNI'),(6,1,'Parque Industrial K-12','admin@invdigital.pe','2026-06-21 21:28:33.238834','Inversiones Digitales EIRL','20456789123','987123654','RUC');
/*!40000 ALTER TABLE `cliente` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `comprobante_numero`
--

DROP TABLE IF EXISTS `comprobante_numero`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `comprobante_numero` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `serie` varchar(10) DEFAULT NULL,
  `tipo_documento` varchar(20) DEFAULT NULL,
  `ultimo_numero` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK2foy5umq475e029m0uj8ak3hd` (`tipo_documento`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `comprobante_numero`
--

LOCK TABLES `comprobante_numero` WRITE;
/*!40000 ALTER TABLE `comprobante_numero` DISABLE KEYS */;
INSERT INTO `comprobante_numero` VALUES (1,'B001','BOLETA',2),(2,'F001','FACTURA',3);
/*!40000 ALTER TABLE `comprobante_numero` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `detalle_cierre_caja`
--

DROP TABLE IF EXISTS `detalle_cierre_caja`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `detalle_cierre_caja` (
  `id_detalle_cierre` bigint NOT NULL AUTO_INCREMENT,
  `cantidad_ventas` int DEFAULT NULL,
  `fecha_registro` datetime(6) DEFAULT NULL,
  `monto_esperado` decimal(18,2) DEFAULT NULL,
  `monto_real` decimal(18,2) DEFAULT NULL,
  `id_cierre` bigint DEFAULT NULL,
  `id_metodo_pago` bigint DEFAULT NULL,
  PRIMARY KEY (`id_detalle_cierre`),
  KEY `FKhpj076jr5ir7ob0t85i2dshsf` (`id_cierre`),
  KEY `FKfvas0l1cjkh7iml99kwrvisqk` (`id_metodo_pago`),
  CONSTRAINT `FKfvas0l1cjkh7iml99kwrvisqk` FOREIGN KEY (`id_metodo_pago`) REFERENCES `metodo_pago` (`id_metodo_pago`),
  CONSTRAINT `FKhpj076jr5ir7ob0t85i2dshsf` FOREIGN KEY (`id_cierre`) REFERENCES `cierre_caja` (`id_cierre`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `detalle_cierre_caja`
--

LOCK TABLES `detalle_cierre_caja` WRITE;
/*!40000 ALTER TABLE `detalle_cierre_caja` DISABLE KEYS */;
/*!40000 ALTER TABLE `detalle_cierre_caja` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `detalle_venta`
--

DROP TABLE IF EXISTS `detalle_venta`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `detalle_venta` (
  `id_detalle_venta` bigint NOT NULL AUTO_INCREMENT,
  `activo` tinyint(1) DEFAULT '1',
  `cantidad` int DEFAULT NULL,
  `fecha_registro` datetime(6) DEFAULT NULL,
  `importe_total` decimal(18,2) DEFAULT NULL,
  `precio_unidad` decimal(18,2) DEFAULT NULL,
  `id_producto` bigint DEFAULT NULL,
  `id_venta` bigint DEFAULT NULL,
  PRIMARY KEY (`id_detalle_venta`),
  KEY `FKsntaik0t9jxcky777753wytsx` (`id_producto`),
  KEY `FKoknpg31rxsqnjxrsu7iy47p1o` (`id_venta`),
  CONSTRAINT `FKoknpg31rxsqnjxrsu7iy47p1o` FOREIGN KEY (`id_venta`) REFERENCES `venta` (`id_venta`),
  CONSTRAINT `FKsntaik0t9jxcky777753wytsx` FOREIGN KEY (`id_producto`) REFERENCES `producto` (`id_producto`)
) ENGINE=InnoDB AUTO_INCREMENT=10 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `detalle_venta`
--

LOCK TABLES `detalle_venta` WRITE;
/*!40000 ALTER TABLE `detalle_venta` DISABLE KEYS */;
INSERT INTO `detalle_venta` VALUES (1,1,1,'2026-06-22 09:55:14.355054',600.00,600.00,3,1),(2,1,1,'2026-06-22 09:55:14.571069',3500.00,3500.00,1,1),(3,1,2,'2026-06-22 10:03:16.768787',271.80,135.90,2,2),(4,1,1,'2026-06-22 22:36:29.376056',100.00,100.00,4,3),(5,1,1,'2026-06-22 22:36:29.391971',600.00,600.00,3,3),(6,1,1,'2026-06-22 22:50:38.442760',100.00,100.00,4,4),(7,1,1,'2026-06-22 22:50:38.457720',135.90,135.90,2,4),(8,1,1,'2026-06-23 00:18:16.734514',135.90,135.90,2,5),(9,1,1,'2026-06-23 00:18:17.104289',100.00,100.00,4,5);
/*!40000 ALTER TABLE `detalle_venta` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `metodo_pago`
--

DROP TABLE IF EXISTS `metodo_pago`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `metodo_pago` (
  `id_metodo_pago` bigint NOT NULL AUTO_INCREMENT,
  `activo` tinyint(1) DEFAULT '1',
  `descripcion` varchar(50) DEFAULT NULL,
  `fecha_registro` datetime(6) DEFAULT NULL,
  PRIMARY KEY (`id_metodo_pago`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `metodo_pago`
--

LOCK TABLES `metodo_pago` WRITE;
/*!40000 ALTER TABLE `metodo_pago` DISABLE KEYS */;
INSERT INTO `metodo_pago` VALUES (1,1,'Efectivo','2026-06-21 23:39:51.000000'),(2,1,'Tarjeta','2026-06-21 23:39:51.000000'),(3,1,'Yape','2026-06-21 23:39:51.000000'),(4,1,'Plin','2026-06-21 23:39:51.000000'),(5,1,'Transferencia','2026-06-21 23:39:51.000000');
/*!40000 ALTER TABLE `metodo_pago` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `producto`
--

DROP TABLE IF EXISTS `producto`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `producto` (
  `id_producto` bigint NOT NULL AUTO_INCREMENT,
  `activo` tinyint(1) DEFAULT '1',
  `codigo` varchar(100) DEFAULT NULL,
  `descripcion` varchar(200) DEFAULT NULL,
  `fecha_registro` datetime(6) DEFAULT NULL,
  `nombre` varchar(100) DEFAULT NULL,
  `precio` decimal(18,2) DEFAULT NULL,
  `precio_compra` decimal(18,2) DEFAULT NULL,
  `stock` int DEFAULT NULL,
  `stock_minimo` int DEFAULT NULL,
  `version` bigint DEFAULT NULL,
  `id_categoria` bigint DEFAULT NULL,
  PRIMARY KEY (`id_producto`),
  KEY `FK9nyueixdsgbycfhf7allg8su` (`id_categoria`),
  CONSTRAINT `FK9nyueixdsgbycfhf7allg8su` FOREIGN KEY (`id_categoria`) REFERENCES `categoria` (`id_categoria`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `producto`
--

LOCK TABLES `producto` WRITE;
/*!40000 ALTER TABLE `producto` DISABLE KEYS */;
INSERT INTO `producto` VALUES (1,1,'LAP001','Laptop Lenovo IdeaPad 3','2026-06-21 06:57:26.944531','Laptop Lenovo IdeaPad 3',3500.00,2800.00,7,2,3,2),(2,1,'MOU001','Mouse gamer RGB 8000 DPI','2026-06-21 06:59:46.654187','Mouse Logitech G203',135.90,80.00,8,3,4,16),(3,1,'MON001','Monitor Full HD IPS 75Hz','2026-06-21 07:08:17.960801','Monitor LG 24\"',600.00,420.00,4,1,3,4),(4,1,'TECL001','Teclado gaming','2026-06-22 22:34:00.255288','Teclado',100.00,70.00,9,3,4,8),(5,1,'AUD001','Auriculares inalámbricos de diadema con cancelación de ruido','2026-06-23 11:49:10.716055','Auriculares Sony WH-1000XM4',1150.00,800.00,10,2,0,16);
/*!40000 ALTER TABLE `producto` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `rol`
--

DROP TABLE IF EXISTS `rol`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `rol` (
  `id_rol` bigint NOT NULL AUTO_INCREMENT,
  `activo` tinyint(1) DEFAULT '1',
  `descripcion` varchar(60) DEFAULT NULL,
  `fecha_registro` datetime(6) DEFAULT NULL,
  PRIMARY KEY (`id_rol`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `rol`
--

LOCK TABLES `rol` WRITE;
/*!40000 ALTER TABLE `rol` DISABLE KEYS */;
INSERT INTO `rol` VALUES (1,1,'ADMINISTRADOR','2026-06-15 23:14:11.000000'),(2,1,'VENDEDOR','2026-06-15 23:14:11.000000');
/*!40000 ALTER TABLE `rol` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `usuario`
--

DROP TABLE IF EXISTS `usuario`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `usuario` (
  `id_usuario` bigint NOT NULL AUTO_INCREMENT,
  `activo` tinyint(1) DEFAULT '1',
  `apellidos` varchar(60) DEFAULT NULL,
  `clave` varchar(100) DEFAULT NULL,
  `correo` varchar(60) DEFAULT NULL,
  `fecha_registro` datetime(6) DEFAULT NULL,
  `nombres` varchar(60) DEFAULT NULL,
  `id_rol` bigint DEFAULT NULL,
  PRIMARY KEY (`id_usuario`),
  KEY `FKmyv3138vvci6kaq3y5kt4cntu` (`id_rol`),
  CONSTRAINT `FKmyv3138vvci6kaq3y5kt4cntu` FOREIGN KEY (`id_rol`) REFERENCES `rol` (`id_rol`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `usuario`
--

LOCK TABLES `usuario` WRITE;
/*!40000 ALTER TABLE `usuario` DISABLE KEYS */;
-- Seeded with BCryptPasswordEncoder: admin@techstore.com / Admin123, vendedor@techstore.com / Vendedor123
INSERT INTO `usuario` VALUES (1,1,'Sistema','$2a$10$Q795D975cG79JIO6VzFsduJow6nz0C30ZL4NSMw9gg5ugaNJlbN3m','admin@techstore.com','2026-06-15 23:18:31.000000','Administrador',1),(2,1,'Ventas','$2a$10$XB7zBtxbE.GRqLmqeaRUxeKt.mXoITcE7DC9flVE1g30E/WwH61SW','vendedor@techstore.com','2026-06-15 23:20:00.000000','Vendedor',2);
/*!40000 ALTER TABLE `usuario` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `venta`
--

DROP TABLE IF EXISTS `venta`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `venta` (
  `id_venta` bigint NOT NULL AUTO_INCREMENT,
  `activo` tinyint(1) DEFAULT '1',
  `fecha_registro` datetime(6) DEFAULT NULL,
  `igv` decimal(18,2) DEFAULT NULL,
  `importe_cambio` decimal(18,2) DEFAULT NULL,
  `importe_recibido` decimal(18,2) DEFAULT NULL,
  `numero` bigint DEFAULT NULL,
  `serie` varchar(10) DEFAULT NULL,
  `subtotal` decimal(18,2) DEFAULT NULL,
  `tipo_documento` varchar(50) DEFAULT NULL,
  `total` decimal(18,2) DEFAULT NULL,
  `id_cliente` bigint DEFAULT NULL,
  `id_metodo_pago` bigint DEFAULT NULL,
  `id_usuario` bigint DEFAULT NULL,
  PRIMARY KEY (`id_venta`),
  KEY `FKsor2qmi3thao7a8or49vlohp9` (`id_cliente`),
  KEY `FKp6029wh7wllfh9mt9sc4oluvg` (`id_metodo_pago`),
  KEY `FKoilu1fdfgmu7sfe0spen005ms` (`id_usuario`),
  CONSTRAINT `FKoilu1fdfgmu7sfe0spen005ms` FOREIGN KEY (`id_usuario`) REFERENCES `usuario` (`id_usuario`),
  CONSTRAINT `FKp6029wh7wllfh9mt9sc4oluvg` FOREIGN KEY (`id_metodo_pago`) REFERENCES `metodo_pago` (`id_metodo_pago`),
  CONSTRAINT `FKsor2qmi3thao7a8or49vlohp9` FOREIGN KEY (`id_cliente`) REFERENCES `cliente` (`id_cliente`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `venta`
--

LOCK TABLES `venta` WRITE;
/*!40000 ALTER TABLE `venta` DISABLE KEYS */;
INSERT INTO `venta` VALUES (1,1,'2026-06-22 09:55:14.225219',625.42,0.00,4100.00,1,'F001',3474.58,'FACTURA',4100.00,4,3,1),(2,1,'2026-06-22 10:03:16.764803',41.46,28.20,300.00,1,'B001',230.34,'BOLETA',271.80,1,1,1),(3,1,'2026-06-22 22:36:29.365067',106.78,50.00,750.00,2,'B001',593.22,'BOLETA',700.00,3,1,1),(4,1,'2026-06-22 22:50:38.438770',35.98,0.00,235.90,2,'F001',199.92,'FACTURA',235.90,6,3,1),(5,1,'2026-06-23 00:18:16.692496',35.98,0.00,235.90,3,'F001',199.92,'FACTURA',235.90,6,4,1);
/*!40000 ALTER TABLE `venta` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-06-23 12:05:37
