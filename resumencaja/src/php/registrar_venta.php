<?php
include 'conexion.php';

// Recibir datos
$descripcion = $_POST['descripcion'] ?? '';
$tipoDocumento = $_POST['tipo_documento'] ?? '';
$numeroDocumento = $_POST['numero_documento'] ?? '';
$metodo = $_POST['metodo'] ?? '';
$monto = floatval(str_replace(',', '.', $_POST['monto'] ?? '0'));
$vuelto = floatval(str_replace(',', '.', $_POST['vuelto'] ?? '0'));
$usuario = $_POST['usuario'] ?? '';
$fecha = date('Y-m-d H:i:s');

// Validar campos básicos
if (empty($metodo) || empty($usuario) || $monto <= 0) {
    http_response_code(400);
    echo "Faltan datos obligatorios";
    exit;
}

$conn->begin_transaction();
$descripcion = "Venta";
try {
    // Insertar en ventas
    $stmt1 = $conn->prepare("INSERT INTO ventas (descripcion, monto_total, metodo_pago, vuelto, fecha, usuario, tipo_documento, numero_documento) 
                             VALUES (?, ?, ?, ?, ?, ?, ?, ?)");
    $stmt1->bind_param("sdssssss", $descripcion, $monto, $metodo, $vuelto, $fecha, $usuario, $tipoDocumento, $numeroDocumento);
    $stmt1->execute();
    $venta_id = $stmt1->insert_id;

    // Insertar en movimientos
    $tipo = 'ingreso';
    $stmt2 = $conn->prepare("INSERT INTO movimientos (tipo, descripcion, monto, fecha, usuario, venta_id) 
                             VALUES (?, ?, ?, ?, ?, ?)");
    $stmt2->bind_param("ssdssi", $tipo, $descripcion, $monto, $fecha, $usuario, $venta_id);
    $stmt2->execute();

    $conn->commit();
    echo "ok";

} catch (Exception $e) {
    $conn->rollback();
    http_response_code(500);
    echo "error: " . $e->getMessage();
}
?>