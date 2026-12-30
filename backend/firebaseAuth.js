const { getAuth } = require("firebase-admin/auth");
const { getFirestore } = require("firebase-admin/firestore");

async function autentikasiMahasiswa(req, res, next) {
    const authorization = req.headers.authorization || "";

    if (!authorization.startsWith("Bearer ")) {
        return res.status(401).json({
            message: "Silakan login terlebih dahulu."
        });
    }

    const token = authorization.substring(7).trim();

    let decodedToken;

    try {
        decodedToken = await getAuth().verifyIdToken(token);
    } catch (error) {
        return res.status(401).json({
            message: "Sesi login tidak valid."
        });
    }

    try {
        const userDoc = await getFirestore()
            .collection("users")
            .doc(decodedToken.uid)
            .get();

        if (!userDoc.exists || userDoc.get("role") !== "mahasiswa") {
            return res.status(403).json({
                message: "Hanya mahasiswa yang dapat mengajukan event."
            });
        }

        req.user = {
            uid: decodedToken.uid,
            email: decodedToken.email || ""
        };

        next();
    } catch (error) {
        return res.status(500).json({
            message: "Gagal memeriksa data pengguna."
        });
    }
}

module.exports = autentikasiMahasiswa;
