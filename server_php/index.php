<?php
// Database Configuration
$host = 'localhost';
$dbname = 'healthradar_db';
$username = 'root'; // Default XAMPP username
$password = '';     // Default XAMPP password is empty

// Connect to MySQL
try {
    $pdo = new PDO("mysql:host=$host;dbname=$dbname;charset=utf8", $username, $password);
    $pdo->setAttribute(PDO::ATTR_ERRMODE, PDO::ERRMODE_EXCEPTION);
} catch (PDOException $e) {
    die("Database Connection Failed: " . $e->getMessage());
}

// Set Timezone
date_default_timezone_set('Asia/Kuala_Lumpur'); // Adjusted to Malaysia Time

// --- HANDLER: POST REQUEST (Receive Data from App) ---
if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    $jsonInput = file_get_contents('php://input');
    $data = json_decode($jsonInput, true);

    if ($data && isset($data['latitude']) && isset($data['longitude'])) {
        $name = htmlspecialchars($data['name'] ?? 'Anonymous');
        $lat = $data['latitude'];
        $lng = $data['longitude'];
        $userAgent = $_SERVER['HTTP_USER_AGENT'] ?? 'Unknown';

        $stmt = $pdo->prepare("INSERT INTO locations (name, latitude, longitude, user_agent) VALUES (?, ?, ?, ?)");
        if ($stmt->execute([$name, $lat, $lng, $userAgent])) {
            header('Content-Type: application/json');
            echo json_encode(['status' => 'success', 'message' => 'Data saved to MySQL']);
        } else {
            http_response_code(500);
            echo json_encode(['status' => 'error', 'message' => 'Database error']);
        }
        exit;
    }
}

// --- HANDLER: GET REQUEST (Show Dashboard) ---
// Fetch latest 50 records
$stmt = $pdo->query("SELECT * FROM locations ORDER BY timestamp DESC LIMIT 50");
$records = $stmt->fetchAll(PDO::FETCH_ASSOC);
?>
<!DOCTYPE html>
<html>
<head>
    <title>Health Radar - Admin Dashboard</title>
    <style>
        body { font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; padding: 20px; background-color: #f4f4f9; }
        h1 { color: #333; }
        table { width: 100%; border-collapse: collapse; background: white; box-shadow: 0 2px 5px rgba(0,0,0,0.1); }
        th, td { border: 1px solid #ddd; padding: 12px; text-align: left; }
        th { background: #007bff; color: white; }
        tr:nth-child(even) { background-color: #f9f9f9; }
        tr:hover { background-color: #f1f1f1; }
        .refresh-btn { display: inline-block; margin-bottom: 15px; padding: 10px 15px; background-color: #28a745; color: white; text-decoration: none; border-radius: 5px; }
    </style>
    <meta http-equiv="refresh" content="30">
</head>
<body>
    <h1>📍 User Location Database</h1>
    <a href="index.php" class="refresh-btn">Refresh List</a>
    <a href="http://localhost/phpmyadmin/index.php?route=/database/structure&db=healthradar_db" target="_blank" class="refresh-btn" style="background-color: #ffc107; color: black;">Manage in phpMyAdmin</a>

    <table>
        <thead>
            <tr>
                <th>ID</th>
                <th>Name</th>
                <th>Time (Malaysia)</th>
                <th>Location (Lat, Lng)</th>
                <th>User Agent (Device)</th>
                <th>Map Link</th>
            </tr>
        </thead>
        <tbody>
            <?php if (empty($records)): ?>
                <tr><td colspan="6" style="text-align:center;">No records found in database.</td></tr>
            <?php else: ?>
                <?php foreach ($records as $row): ?>
                <tr>
                    <td><?php echo $row['id']; ?></td>
                    <td><strong><?php echo htmlspecialchars($row['name']); ?></strong></td>
                    <td><?php echo $row['timestamp']; ?></td>
                    <td><?php echo $row['latitude'] . ", " . $row['longitude']; ?></td>
                    <td style="font-size: 0.8em; color: #666;"><?php echo htmlspecialchars($row['user_agent']); ?></td>
                    <td><a href="https://www.google.com/maps?q=<?php echo $row['latitude']; ?>,<?php echo $row['longitude']; ?>" target="_blank">View on Google Maps</a></td>
                </tr>
                <?php endforeach; ?>
            <?php endif; ?>
        </tbody>
    </table>
</body>
</html>
