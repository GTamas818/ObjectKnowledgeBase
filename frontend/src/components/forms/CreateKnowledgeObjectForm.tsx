import { useEffect, useState } from "react";
import { getMlModels, type MlModelResponse } from "../../api/mlModelApi";

import {
    Button,
    TextField,
    Stack,
    Autocomplete,
    Paper,
    Typography
} from "@mui/material";

import {
    createKnowledgeObject
} from "../../api/knowledgeObjectApi";
import { getErrorMessage } from "../../api/errorUtils";


interface Props {
    onCreated: () => void;
    onSuccess: () => void;
    onError: (message: string) => void;
}


export default function CreateKnowledgeObjectForm({ onCreated, onSuccess, onError }: Props) {

    const [displayName, setDisplayName] = useState("");
    const [mlLabel, setMlLabel] = useState("");
    const [description, setDescription] = useState("");

    const [mlModels, setMlModels] =
        useState<MlModelResponse[]>([]);

    const [selectedModel, setSelectedModel] =
        useState<MlModelResponse | null>(null);


    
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


    async function handleSubmit(
        e: React.FormEvent
    ) {

        e.preventDefault();

        if (!selectedModel) {
            return;
        }

        try {

            await createKnowledgeObject({

                displayName,
                mlLabel,
                description,
                mlModelId: selectedModel.id

            });

            setDisplayName("");
            setMlLabel("");
            setDescription("");
            setSelectedModel(null);

            onCreated();
            onSuccess();

        } catch (error) {

            console.error(error);

            onError(getErrorMessage(error));

        }

    }



    return (

        <Paper sx={{ p: 2, mb: 3 }}>

            <Typography variant="h6" sx={{ mb: 1 }}>
                Create Knowledge Object
            </Typography>

            <Stack
                spacing={2}
                component="form"
                onSubmit={handleSubmit}
            >

                <Autocomplete
                    options={mlModels}
                    value={selectedModel}
                    onChange={(_, value) => setSelectedModel(value)}
                    getOptionLabel={(option) =>
                        `${option.name} ${option.version}`
                    }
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
                    value={displayName}
                    onChange={(e) => setDisplayName(e.target.value)}
                    fullWidth
                />

                <TextField
                    label="ML Label"
                    value={mlLabel}
                    onChange={(e) => setMlLabel(e.target.value)}
                    fullWidth
                />

                <TextField
                    label="Description"
                    value={description}
                    onChange={(e) => setDescription(e.target.value)}
                    multiline
                    rows={3}
                    fullWidth
                />

                <Button
                    type="submit"
                    variant="contained"
                >
                    Create
                </Button>

            </Stack>

        </Paper>

    );

}