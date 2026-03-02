<?php
header("Content-Type: application/json");
include "conexion.php";

$fechaHoy = $_GET['fecha'] ?? date('Y-m-d');
$usuario = $_GET['usuario'] ?? '';
$rol = $_GET['rol'] ?? '';

try {
    if ($rol === 'admin') {
        if (empty($usuario)) {
            // Admin sin filtro por usuario
            $ingresosQuery = $conn->prepare("SELECT SUM(monto) AS total_ingresos FROM movimientos WHERE tipo = 'ingreso' AND DATE(fecha) = ?");
            $ingresosQuery->bind_param("s", $fechaHoy);
            $ingresosQuery->execute();
            $resultIngresos = $ingresosQuery->get_result();
            $totalIngresos = $resultIngresos->fetch_assoc()['total_ingresos'] ?? 0;
            $resultIngresos->free();

            $egresosQuery = $conn->prepare("SELECT SUM(monto) AS total_egresos FROM movimientos WHERE tipo = 'egreso' AND DATE(fecha) = ?");
            $egresosQuery->bind_param("s", $fechaHoy);
            $egresosQuery->execute();
            $resultEgresos = $egresosQuery->get_result();
            $totalEgresos = $resultEgresos->fetch_assoc()['total_egresos'] ?? 0;
            $resultEgresos->free();

            $movimientosQuery = $conn->prepare("
                SELECT 
                    m.id,
                    v.metodo_pago,
                    DATE_FORMAT(m.fecha, '%H:%i') AS hora,
                    m.tipo,
                    m.descripcion,
                    m.monto,
                    m.usuario,
                    v.tipo_documento,
                    v.numero_documento
                FROM movimientos m
                LEFT JOIN ventas v ON m.venta_id = v.id
                WHERE DATE(m.fecha) = ?
            ");
            $movimientosQuery->bind_param("s", $fechaHoy);
        } else {
            // Admin con filtro por usuario específico
            $ingresosQuery = $conn->prepare("SELECT SUM(monto) AS total_ingresos FROM movimientos WHERE tipo = 'ingreso' AND DATE(fecha) = ? AND usuario = ?");
            $ingresosQuery->bind_param("ss", $fechaHoy, $usuario);
            $ingresosQuery->execute();
            $resultIngresos = $ingresosQuery->get_result();
            $totalIngresos = $resultIngresos->fetch_assoc()['total_ingresos'] ?? 0;
            $resultIngresos->free();

            $egresosQuery = $conn->prepare("SELECT SUM(monto) AS total_egresos FROM movimientos WHERE tipo = 'egreso' AND DATE(fecha) = ? AND usuario = ?");
            $egresosQuery->bind_param("ss", $fechaHoy, $usuario);
            $egresosQuery->execute();
            $resultEgresos = $egresosQuery->get_result();
            $totalEgresos = $resultEgresos->fetch_assoc()['total_egresos'] ?? 0;
            $resultEgresos->free();

            $movimientosQuery = $conn->prepare("
                SELECT 
                    m.id,
                    v.metodo_pago,
                    DATE_FORMAT(m.fecha, '%H:%i') AS hora,
                    m.tipo,
                    m.descripcion,
                    m.monto,
                    m.usuario,
                    v.tipo_documento,
                    v.numero_documento
                FROM movimientos m
                LEFT JOIN ventas v ON m.venta_id = v.id
                WHERE DATE(m.fecha) = ? AND m.usuario = ?
            ");
            $movimientosQuery->bind_param("ss", $fechaHoy, $usuario);
        }
    } else {
        // Usuario normal
        $ingresosQuery = $conn->prepare("SELECT SUM(monto) AS total_ingresos FROM movimientos WHERE tipo = 'ingreso' AND DATE(fecha) = ? AND usuario = ?");
        $ingresosQuery->bind_param("ss", $fechaHoy, $usuario);
        $ingresosQuery->execute();
        $resultIngresos = $ingresosQuery->get_result();
        $totalIngresos = $resultIngresos->fetch_assoc()['total_ingresos'] ?? 0;
        $resultIngresos->free();

        $egresosQuery = $conn->prepare("SELECT SUM(monto) AS total_egresos FROM movimientos WHERE tipo = 'egreso' AND DATE(fecha) = ? AND usuario = ?");
        $egresosQuery->bind_param("ss", $fechaHoy, $usuario);
        $egresosQuery->execute();
        $resultEgresos = $egresosQuery->get_result();
        $totalEgresos = $resultEgresos->fetch_assoc()['total_egresos'] ?? 0;
        $resultEgresos->free();

        $movimientosQuery = $conn->prepare("
            SELECT 
                m.id,
                v.metodo_pago,
                DATE_FORMAT(m.fecha, '%H:%i') AS hora,
                m.tipo,
                m.descripcion,
                m.monto,
                m.usuario,
                v.tipo_documento,
                v.numero_documento
            FROM movimientos m
            LEFT JOIN ventas v ON m.venta_id = v.id
            WHERE DATE(m.fecha) = ? AND m.usuario = ?
        ");
        $movimientosQuery->bind_param("ss", $fechaHoy, $usuario);
    }

    $movimientosQuery->execute();
    $resMov = $movimientosQuery->get_result();
    $movimientos = [];

    while ($row = $resMov->fetch_assoc()) {
        $movimientos[] = $row;
    }

    echo json_encode([
        "success" => true,
        "ingresos" => (float) $totalIngresos,
        "egresos" => (float) $totalEgresos,
        "saldo" => (float) ($totalIngresos - $totalEgresos),
        "movimientos" => $movimientos
    ]);
} catch (Exception $e) {
    echo json_encode([
        "success" => false,
        "message" => "Error: " . $e->getMessage()
    ]);
}
?>