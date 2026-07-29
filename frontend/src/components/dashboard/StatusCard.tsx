import { Card, CardContent, Chip, Stack, Typography } from "@mui/material";

interface Props {
    title: string;
    isOnline?: boolean;
}

export default function StatusCard({ title, isOnline }: Props) {
    return (
        <Card
            sx={{
                height: "60%",
                display: "flex",
                justifyContent: "center",
                alignItems: "center",
                background: "linear-gradient(135deg, #eaf4ff 0%, #f5f7fa 100%)",
                border: "1px solid #dae9ff"
            }}
        >
            <CardContent
                sx={{
                    marginTop: 2,
                    marginBottom: 1
                }}
            >
                <Stack direction="row" spacing={10} sx={{ alignItems: "center" }}>
                    <Typography variant="h6" color="text.secondary">
                        {title}
                    </Typography>

                    {isOnline && (
                        <Chip
                            label="Online"
                            color="success"
                        />
                    )}

                    {!isOnline && (
                        <Chip
                            label="Offline"
                            color="error"
                        />
                    )}
                </Stack>
            </CardContent>
        </Card>
    );
}