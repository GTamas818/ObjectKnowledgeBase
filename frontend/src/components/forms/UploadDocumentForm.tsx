import { useState } from "react";
import { uploadDocument } from "../../api/documentApi";
import { Button, Paper, Typography } from "@mui/material";

interface Props {
    knowledgeObjectId: number;
    onUploaded: () => void;
    onSuccess: () => void;
    onError: () => void;
}

export default function UploadDocumentForm({ knowledgeObjectId, onUploaded, onSuccess, onError }: Props) {
    
    const [selectedFile, setSelectedFile] =
        useState<File | null>(null);

    const [uploading, setUploading] =
        useState(false);
    
    
    async function handleUpload() {

        if (!selectedFile) {
            return;
        }

        setUploading(true);

        try {

            await uploadDocument(
                knowledgeObjectId,
                selectedFile
            );

            setSelectedFile(null);

            onUploaded();

            onSuccess();

        } catch (error) {

            console.error(error);

            onError();

        } finally {

            setUploading(false);

        }
    }

    
    return (

        //<div style={{ display: "flex", alignItems: "center", gap: "1rem" }}>
        <Paper sx={{ p: 2, mb: 3, display: "flex", alignItems: "center", gap: 2 }}>

            <Typography>

                {selectedFile?.name ?? "No file selected"}

            </Typography>

            <Button
                variant="outlined"
                component="label"
            >
                Choose file

                <input
                    hidden
                    type="file"
                    onChange={(event) => {

                        const file =
                            event.target.files?.[0];

                        setSelectedFile(
                            file ?? null
                        );

                    }}
                />
            </Button>

            <Button

                disabled={!selectedFile || uploading}

                variant="contained"

                onClick={handleUpload}

            >

                Upload

            </Button>

        </Paper>
        //</div>
    );
}