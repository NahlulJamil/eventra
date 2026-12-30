const express = require("express");
const multer = require("multer");
const autentikasiMahasiswa = require("./firebaseAuth");
const { uploadFile, hapusFile } = require("./supabaseStorage");

const router = express.Router();

const upload = multer({
    storage: multer.memoryStorage(),
    limits: {
        fileSize: 10 * 1024 * 1024,
        files: 2
    }
}).fields([
    { name: "poster", maxCount: 1 },
    { name: "proposal", maxCount: 1 }
]);

function validPoster(file) {
    if (file.mimetype === "image/jpeg") {
        return file.buffer.length >= 3 &&
            file.buffer[0] === 0xff &&
            file.buffer[1] === 0xd8 &&
            file.buffer[2] === 0xff;
    }

    if (file.mimetype === "image/png") {
        return file.buffer.subarray(0, 8)
            .equals(Buffer.from([
                137, 80, 78, 71, 13, 10, 26, 10
            ]));
    }

    return false;
}

function validProposal(file) {
    return file.mimetype === "application/pdf" &&
        file.buffer.subarray(0, 5).toString() === "%PDF-";
}

router.post(
    "/pengajuan",
    autentikasiMahasiswa,
    (req, res, next) => {
        upload(req, res, (error) => {
            if (error) {
                return res.status(400).json({
                    message: error.code === "LIMIT_FILE_SIZE"
                        ? "Ukuran maksimal setiap file adalah 10 MB."
                        : "Format permintaan upload tidak sesuai."
                });
            }

            next();
        });
    },
    async (req, res) => {
        const poster = req.files?.poster?.[0];
        const proposal = req.files?.proposal?.[0];

        if (!poster || !proposal) {
            return res.status(400).json({
                message: "Poster dan proposal wajib diunggah."
            });
        }

        if (!validPoster(poster)) {
            return res.status(400).json({
                message: "Poster harus berformat JPG atau PNG."
            });
        }

        if (!validProposal(proposal)) {
            return res.status(400).json({
                message: "Proposal harus berformat PDF."
            });
        }

        let posterPath = null;

        try {
            posterPath = await uploadFile(
                req.user.uid,
                poster,
                "poster"
            );

            let proposalPath;

            try {
                proposalPath = await uploadFile(
                    req.user.uid,
                    proposal,
                    "proposal"
                );
            } catch (error) {
                try {
                    await hapusFile(posterPath);
                } catch (hapusError) {
                    console.error(
                        "Gagal membersihkan poster:",
                        hapusError.message
                    );
                }

                throw error;
            }

            return res.status(201).json({
                message: "Poster dan proposal berhasil diunggah.",
                posterId: posterPath.split("/").pop(),
                proposalId: proposalPath.split("/").pop(),
                posterPath,
                proposalPath
            });

        } catch (error) {
            console.error(
                "Gagal upload ke Supabase:",
                error.message
            );

            return res.status(500).json({
                message: "Gagal menyimpan file ke Supabase."
            });
        }
    }
);

module.exports = router;
