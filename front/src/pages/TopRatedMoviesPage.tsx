import Alert from '@mui/material/Alert'
import Card from '@mui/material/Card'
import List from '@mui/material/List'
import ListItem from '@mui/material/ListItem'
import ListItemText from '@mui/material/ListItemText'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { useCallback } from 'react'
import { fetchTopRatedMovies } from '../api/cinemaApi.ts'
import { useRemoteView } from '../api/useRemoteView.ts'
import LoadingIndicator from '../components/LoadingIndicator.tsx'

export default function TopRatedMoviesPage() {
  const loadTopRatedMovies = useCallback(() => fetchTopRatedMovies(), [])
  const { view: movies, errorMessage } = useRemoteView(loadTopRatedMovies)

  return (
    <Stack spacing={2}>
      <Typography variant="h4" component="h1">Películas mejor calificadas</Typography>
      {errorMessage && <Alert severity="error">{errorMessage}</Alert>}
      {!errorMessage && !movies && <LoadingIndicator />}
      {movies && movies.length === 0 && <Alert severity="info">Todavía no hay calificaciones.</Alert>}
      {movies && movies.length > 0 && (
        <Card>
          <List>
            {movies.map((movie, index) => (
              <ListItem key={movie.movieId} divider={index < movies.length - 1}>
                <ListItemText
                  primary={`${index + 1}. ${movie.title}`}
                  secondary={`★ ${movie.average.toFixed(1)} · ${movie.count} calificaciones`}
                />
              </ListItem>
            ))}
          </List>
        </Card>
      )}
    </Stack>
  )
}