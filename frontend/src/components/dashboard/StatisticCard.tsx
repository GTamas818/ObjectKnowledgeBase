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
            sx={{
                height: "100%",
                background: "linear-gradient(135deg, #eaf4ff 0%, #f5f7fa 100%)",
                border: "1px solid #dae9ff"
            }}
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