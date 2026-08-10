import { useState } from "react";
import {
    Button,
    TextField,
    Stack,
    Paper,
    Typography
} from "@mui/material";

import {
    createMlModel
} from "../../api/mlModelApi";
import { getErrorMessage } from "../../api/errorUtils";


interface Props {
    onCreated: () => void;
    onSuccess: () => void;
    onError: (message: string) => void;
}


export default function CreateMlModelForm({ onCreated, onSuccess, onError }: Props) {

    const [name, setName] = useState("");
    const [version, setVersion] = useState("");
    const [description, setDescription] = useState("");


    async function handleSubmit(
        event: React.FormEvent
    ) {
        event.preventDefault();

        try {

            await createMlModel({
                name,
                version,
                description
            });


            setName("");
            setVersion("");
            setDescription("");

            onCreated();
            onSuccess();

        } catch (error) {

            console.error(
                "Failed to create ML model",
                error
            );

            onError(getErrorMessage(error));

        }
    }


    return (

        <Paper sx={{ p: 2, mb: 3 }}>

            <Typography variant="h6" sx={{ mb: 1 }}>
                Create ML Model
            </Typography>

            <Stack
                spacing={2}
                component="form"
                onSubmit={handleSubmit}
            >

                <TextField
                    label="Name"
                    value={name}
                    onChange={(e) =>
                        setName(e.target.value)
                    }
                />

                <TextField
                    label="Version"
                    value={version}
                    onChange={(e) =>
                        setVersion(e.target.value)
                    }
                />

                <TextField
                    label="Description"
                    value={description}
                    onChange={(e) =>
                        setDescription(e.target.value)
                    }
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