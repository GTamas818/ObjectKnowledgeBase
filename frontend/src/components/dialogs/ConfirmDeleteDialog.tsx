import {
    Button,
    Dialog,
    DialogActions,
    DialogContent,
    DialogTitle
} from "@mui/material";

interface Props {

    open: boolean;

    title: string;

    message: string;

    onCancel: () => void;

    onConfirm: () => void;
}

export default function ConfirmDeleteDialog({
    open,
    title,
    message,
    onCancel,
    onConfirm
}: Props) {

    return (

        <Dialog
            open={open}
            onClose={onCancel}
        >

            <DialogTitle>
                {title}
            </DialogTitle>

            <DialogContent>
                {message}
            </DialogContent>

            <DialogActions>

                <Button
                    onClick={onCancel}
                >
                    Cancel
                </Button>

                <Button
                    color="error"
                    variant="contained"
                    onClick={onConfirm}
                >
                    Delete
                </Button>

            </DialogActions>

        </Dialog>

    );

}