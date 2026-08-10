import { Card, CardContent, Chip, Stack, Typography } from "@mui/material";

interface Props {
    title: string;
    isOnline?: boolean;
}

export default function StatusCard({ title, isOnline }: Props) {
    return (
        <Card
            sx={(theme) => ({
                height: "60%",
                display: "flex",
                justifyContent: "center",
                alignItems: "center",
                background: theme.palette.mode === "light"
                    ? "linear-gradient(135deg, #eaf4ff 0%, #f5f7fa 100%)"
                    : "linear-gradient(125deg, #263238 0%, #1e293b 100%)",
                border: theme.palette.mode === "light"
                    ? "1px solid #dae9ff"
                    : "1px solid #1a293b"
            })}
        >
            <CardContent
                sx={{
                    marginTop: 2.04,
                    marginBottom: 1
                }}
            >
                <Stack direction="row" spacing={18} sx={{ alignItems: "center" }}>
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