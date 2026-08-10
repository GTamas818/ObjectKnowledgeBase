import { useEffect, useState } from "react";
import {
    Autocomplete,
    Button,
    Dialog,
    DialogActions,
    DialogContent,
    DialogTitle,
    Stack,
    TextField
} from "@mui/material";

import { getMlModels, type MlModelResponse } from "../../api/mlModelApi";
import { updateKnowledgeObject } from "../../api/knowledgeObjectApi";
import { getErrorMessage } from "../../api/errorUtils";
import type { KnowledgeObjectResponse } from "../../types/knowledgeObject";

interface Props {
    open: boolean;
    model: KnowledgeObjectResponse | null;
    onClose: () => void;
    onUpdated: () => void;
    onSuccess: () => void;
    onError: (message: string) => void;
}

interface FormState {
    displayName: string;
    mlLabel: string;
    description: string;
}

export default function EditKnowledgeObjectDialog({
    open,
    model,
    onClose,
    onUpdated,
    onSuccess,
    onError
}: Props) {

    const createInitialFormState = (
        currentModel: KnowledgeObjectResponse | null
    ): FormState => ({
        displayName: currentModel?.displayName ?? "",
        mlLabel: currentModel?.mlLabel ?? "",
        description: currentModel?.description ?? ""
    });

    const [form, setForm] = useState<FormState>(() => createInitialFormState(model));
    const [mlModels, setMlModels] = useState<MlModelResponse[]>([]);
    const dialogKey = open && model ? `knowledge-object-${model.id}` : "closed";

    useEffect(() => {

        if (!open || !model) {
            return;
        }

        // eslint-disable-next-line react-hooks/set-state-in-effect
        setForm(createInitialFormState(model));

    }, [open, model]);

    useEffect(() => {
        async function loadModels() {
            try {
                const data = await getMlModels();
                setMlModels(data);
            } catch (error) {
                console.error(error);
            }
        }

        void loadModels();
    }, []);

    /*const selectedModel = useMemo(() => {
        if (!model || mlModels.length === 0) {
            return null;
        }

        return (
            mlModels.find((candidate) => candidate.id === model.mlModelId) ?? null
        );
    }, [model, mlModels]);*/


    const [selectedMlModel, setSelectedMlModel] =
        useState<MlModelResponse | null>(null);
    
    useEffect(() => {

        if (!model) {

            // eslint-disable-next-line react-hooks/set-state-in-effect
            setSelectedMlModel(null);

            return;

        }

        const found =
            mlModels.find(
                candidate => candidate.id === model.mlModelId
            ) ?? null;

        setSelectedMlModel(found);

    }, [model, mlModels]);


    async function handleSave() {
        if (!model || !selectedMlModel) {
            return;
        }

        try {
            await updateKnowledgeObject(model.id, {
                displayName: form.displayName,
                mlLabel: form.mlLabel,
                description: form.description,
                mlModelId: selectedMlModel.id
            });

            onUpdated();
            onSuccess();
            onClose();
        } catch (error) {
            console.error(error);
            onError(getErrorMessage(error));
        }
    }

    return (
        <Dialog key={dialogKey} open={open} onClose={onClose} fullWidth maxWidth="sm">
            <DialogTitle>
                Edit Knowledge Object
            </DialogTitle>

            <DialogContent>
                <Stack spacing={2} sx={{ mt: 1 }}>
                    <Autocomplete
                        options={mlModels}
                        value={selectedMlModel}
                        onChange={(_, value) => {
                            if (!value) {
                                return;
                            }

                            setSelectedMlModel(value);
                        }}
                        getOptionLabel={(option) => `${option.name} ${option.version}`}
                        isOptionEqualToValue={(option, value) => option.id === value.id}
                        renderInput={(params) => (
                            <TextField
                                {...params}
                                label="ML Model"
                                required
                            />
                        )}
                    />

                    <TextField
                        label="Display Name"
                        value={form.displayName}
                        onChange={(e) => setForm((prev) => ({ ...prev, displayName: e.target.value }))}
                        fullWidth
                    />

                    <TextField
                        label="ML Label"
                        value={form.mlLabel}
                        onChange={(e) => setForm((prev) => ({ ...prev, mlLabel: e.target.value }))}
                        fullWidth
                    />

                    <TextField
                        label="Description"
                        value={form.description}
                        onChange={(e) => setForm((prev) => ({ ...prev, description: e.target.value }))}
                        multiline
                        rows={3}
                        fullWidth
                    />
                </Stack>
            </DialogContent>

            <DialogActions>
                <Button onClick={onClose}>
                    Cancel
                </Button>

                <Button variant="contained" onClick={handleSave}>
                    Save
                </Button>
            </DialogActions>
        </Dialog>
    );
}