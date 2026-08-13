import { useEffect, useState } from "react";
import {
    Autocomplete,
    Button,
    Dialog,
    DialogActions,
    DialogContent,
    DialogTitle,
    Stack,
    TextField,
    Typography
} from "@mui/material";

import { getMlModels, type MlModelResponse } from "../../api/mlModelApi";
import type { KnowledgeObjectResponse } from "../../types/knowledgeObject";

interface Props {
    open: boolean;
    knowledgeObjects: KnowledgeObjectResponse[];
    onClose: () => void;
    onConfirm: (targetModel: MlModelResponse) => void;
}

export default function ReassignKnowledgeObjectsDialog({
    open,
    knowledgeObjects,
    onClose,
    onConfirm
}: Props) {
    const [mlModels, setMlModels] = useState<MlModelResponse[]>([]);
    const [targetModel, setTargetModel] = useState<MlModelResponse | null>(null);

    useEffect(() => {

        async function loadModels() {
            try {
                const data = await getMlModels();
                setMlModels(data);
            } catch (error) {
                console.error(error);
            }
        }

        if (open) {
            void loadModels();
        }

    }, [open]);

    useEffect(() => {

        if (!open) {
            // eslint-disable-next-line react-hooks/set-state-in-effect
            setTargetModel(null);
        }

    }, [open]);

    return (
        <Dialog open={open} onClose={onClose} fullWidth maxWidth="sm">
            <DialogTitle>Reassign Selected Knowledge Objects</DialogTitle>

            <DialogContent>
                <Stack spacing={2} sx={{ mt: 1 }}>
                    <Typography variant="body2" color="text.secondary">
                        {knowledgeObjects.length} knowledge object{knowledgeObjects.length === 1 ? "" : "s"} will be moved to a different ML model.
                    </Typography>

                    <Autocomplete
                        options={mlModels}
                        value={targetModel}
                        onChange={(_, value) => setTargetModel(value)}
                        getOptionLabel={(option) => `${option.name} ${option.version}`}
                        isOptionEqualToValue={(option, value) => option.id === value.id}
                        renderInput={(params) => (
                            <TextField
                                {...params}
                                label="Target ML Model"
                                required
                            />
                        )}
                    />
                </Stack>
            </DialogContent>

            <DialogActions>
                <Button onClick={onClose}>Cancel</Button>

                <Button
                    variant="contained"
                    onClick={() => {
                        if (targetModel) {
                            onConfirm(targetModel);
                        }
                    }}
                    disabled={!targetModel}
                >
                    Save
                </Button>
            </DialogActions>
        </Dialog>
    );
}