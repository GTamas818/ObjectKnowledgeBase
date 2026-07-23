import { Typography, Paper, Box } from '@mui/material'

export default function DashboardPage() {
  return (
    <Paper sx={{ p: 4 }}>
      <Typography variant="h4" gutterBottom>
        Dashboard
      </Typography>

      <Box sx={{ mt: 2 }}>
        <Typography>
          Welcome to the Object Knowledge Base administration panel.
        </Typography>
      </Box>
    </Paper>
  )
}