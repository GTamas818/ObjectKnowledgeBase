import { createTheme } from '@mui/material/styles'

export function createAppTheme(mode: "light" | "dark") {
  return createTheme({
    palette: {
      mode,
      primary: {
        main: '#1976d2',
      },
      secondary: {
        main: '#455a64',
      },
    },
    shape: {
      borderRadius: 12,
    },
  });
}