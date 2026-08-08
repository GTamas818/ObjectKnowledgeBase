import { forwardRef, useImperativeHandle, useRef, useState } from "react";
import {
    Button,
    Dialog,
    DialogActions,
    DialogContent,
    DialogTitle,
    TextField,
    Stack
} from "@mui/material";

import type { MlModelResponse } from "../../api/mlModelApi";
import { updateMlModel } from "../../api/mlModelApi";
import { getErrorMessage } from "../../api/errorUtils";

interface Props {
    open: boolean;
    model: MlModelResponse | null;
    onClose: () => void;
    onUpdated: () => void;
    onSuccess: () => void;
    onError: (message: string) => void;
}

interface FormState {
    name: string;
    version: string;
    description?: string;
}

interface EditMlModelFormHandle {
    getForm: () => FormState;
}

interface EditMlModelFormProps {
    model: MlModelResponse | null;
}

function createInitialFormState(currentModel: MlModelResponse | null): FormState {
    return {
        name: currentModel?.name ?? "",
        version: currentModel?.version ?? "",
        description: currentModel?.description ?? ""
    };
}

const EditMlModelForm = forwardRef<EditMlModelFormHandle, EditMlModelFormProps>(function EditMlModelForm({ model }, ref) {
    const [form, setForm] = useState<FormState>(() => createInitialFormState(model));

    useImperativeHandle(ref, () => ({
        getForm: () => form
    }), [form]);

    return (
        <Stack spacing={2} sx={{ mt: 1 }}>
            <TextField
                label="Name"
                value={form.name}
                onChange={(e) => setForm((prev) => ({ ...prev, name: e.target.value }))}
            />

            <TextField
                label="Version"
                value={form.version}
                onChange={(e) => setForm((prev) => ({ ...prev, version: e.target.value }))}
            />

            <TextField
                label="Description"
                value={form.description ?? ""}
                onChange={(e) => setForm((prev) => ({ ...prev, description: e.target.value }))}
            />
        </Stack>
    );
});

export default function EditMlModelDialog({
    open,
    model,
    onClose,
    onUpdated,
    onSuccess,
    onError
}: Props) {

    const dialogKey = open && model ? `model-${model.id}` : "closed";
    const formRef = useRef<EditMlModelFormHandle>(null);

    async function handleSave() {

        if (!model) return;

        const form = formRef.current?.getForm();

        if (!form) return;

        try {

            await updateMlModel(model.id, {
                name: form.name,
                version: form.version,
                description: form.description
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
        <Dialog key={dialogKey} open={open} onClose={onClose} fullWidth>

            <DialogTitle>
                Edit ML Model
            </DialogTitle>

            <DialogContent>

                <EditMlModelForm key={dialogKey} ref={formRef} model={model} />

            </DialogContent>

            <DialogActions>

                <Button onClick={onClose}>
                    Cancel
                </Button>

                <Button
                    variant="contained"
                    onClick={handleSave}
                >
                    Save
                </Button>

            </DialogActions>

        </Dialog>
    );
}