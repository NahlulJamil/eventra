const express = require("express");
const { initializeApp, cert } = require("firebase-admin/app");
const serviceAccount = require("./serviceAccountKey.json");
const uploadRoutes = require("./uploadRoutes");

initializeApp({
    credential: cert(serviceAccount)
});

const app = express();
const PORT = process.env.PORT || 3000;

app.use(express.json());

app.get("/health", (req, res) => {
    res.json({
        status: "success",
        message: "Eventra API berjalan"
    });
});

app.use("/api/upload", uploadRoutes);

app.listen(PORT, "0.0.0.0", () => {
    console.log(`Eventra API berjalan di port ${PORT}`);
});
