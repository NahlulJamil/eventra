const { randomUUID } = require("node:crypto");
const { supabase, supabaseBucket } = require("./supabaseClient");

async function uploadFile(userId, file, jenisFile) {
    const ekstensi = {
        "image/jpeg": "jpg",
        "image/png": "png",
        "application/pdf": "pdf"
    }[file.mimetype];

    if (!ekstensi) {
        throw new Error("Format file tidak didukung.");
    }

    const namaFile = `${randomUUID()}.${ekstensi}`;
    const lokasiFile = `${userId}/${jenisFile}/${namaFile}`;

    const { error } = await supabase.storage
        .from(supabaseBucket)
        .upload(lokasiFile, file.buffer, {
            contentType: file.mimetype,
            upsert: false
        });

    if (error) {
        throw new Error(`Gagal upload ke Supabase: ${error.message}`);
    }

    return lokasiFile;
}

async function hapusFile(lokasiFile) {
    const { error } = await supabase.storage
        .from(supabaseBucket)
        .remove([lokasiFile]);

    if (error) {
        throw new Error(`Gagal menghapus file: ${error.message}`);
    }
}

module.exports = {
    uploadFile,
    hapusFile
};
