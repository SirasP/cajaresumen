<?php
header('Content-Type: application/json');
include 'conexion.php';

$usuario = $_GET['usuario'] ?? '';
$rol = $_GET['rol'] ?? '';
$fechaInicio = $_GET['fechaInicio'] ?? null;
$fechaFin = $_GET['fechaFin'] ?? null;

$datos = [];

try {
    if ($rol === 'admin') {
        $query = "SELECT usuario, metodo_pago, SUM(monto_total) AS total FROM ventas";
        $condiciones = [];

        if ($fechaInicio && $fechaFin) {
            $condiciones[] = "DATE(fecha) BETWEEN ? AND ?";
        }

        if (!empty($condiciones)) {
            $query .= " WHERE " . implode(" AND ", $condiciones);
        }

        $query .= " GROUP BY usuario, metodo_pago";

        $stmt = $conn->prepare($query);

        if ($fechaInicio && $fechaFin) {
            $stmt->bind_param("ss", $fechaInicio, $fechaFin);
        }

    } else {
        $query = "SELECT usuario, metodo_pago, SUM(monto_total) AS total FROM ventas WHERE usuario = ?";
        $condiciones = [];

        if ($fechaInicio && $fechaFin) {
            $condiciones[] = "DATE(fecha) BETWEEN ? AND ?";
        }

        if (!empty($condiciones)) {
            $query .= " AND " . implode(" AND ", $condiciones);
        }

        $query .= " GROUP BY usuario, metodo_pago";

        $stmt = $conn->prepare($query);

        if ($fechaInicio && $fechaFin) {
            $stmt->bind_param("sss", $usuario, $fechaInicio, $fechaFin);
        } else {
            $stmt->bind_param("s", $usuario);
        }
    }

    $stmt->execute();
    $result = $stmt->get_result();

    while ($row = $result->fetch_assoc()) {
        $datos[] = [
            'usuario' => $row['usuario'],
            'metodo' => $row['metodo_pago'],
            'total' => (float)$row['total']
        ];
    }

    echo json_encode($datos, JSON_UNESCAPED_UNICODE);

    $stmt->close();
    $conn->close();

} catch (Exception $e) {
    http_response_code(500);
    echo json_encode(["error" => "❌ Error en el servidor: " . $e->getMessage()]);
}
