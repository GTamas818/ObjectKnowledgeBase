import { Box, Card, CardContent, Stack, Typography } from "@mui/material";
import type { ReactNode } from "react";

interface Props {
    title: string;
    value: number;
    icon: ReactNode;
}

export default function StatisticCard({ title, value, icon }: Props) {
    return (
        <Card
            sx={(theme) => ({
                height: "100%",
                background: theme.palette.mode === "light"
                    ? "linear-gradient(135deg, #eaf4ff 0%, #f5f7fa 100%)"
                    : "linear-gradient(135deg, #263238 0%, #1e293b 100%)",
                border: theme.palette.mode === "light"
                    ? "1px solid #dae9ff"
                    : "1px solid #1a293b"
            })}
        >
            <CardContent>
                <Stack direction="row" spacing={2} sx={{ alignItems: "center" }}>
                    <Box sx={{ display: "flex", alignItems: "center", justifyContent: "center", minWidth: 48, color: "#1976d2" }}>
                        {icon}
                    </Box>
                    <Box>
                        <Typography variant="h6" color="text.secondary">
                            {title}
                        </Typography>
                        <Typography variant="h3" component="div" color="text.primary">
                            {value}
                        </Typography>
                    </Box>
                </Stack>
            </CardContent>
        </Card>
    );
}