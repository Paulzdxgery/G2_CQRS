import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Card from '@mui/material/Card'
import Chip from '@mui/material/Chip'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import FormControl from '@mui/material/FormControl'
import InputLabel from '@mui/material/InputLabel'
import MenuItem from '@mui/material/MenuItem'
import Rating from '@mui/material/Rating'
import Select from '@mui/material/Select'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router'
import { fetchMovieRating, rateMovie } from '../api/cinemaApi.ts'
import { useRemoteView } from '../api/useRemoteView.ts'
import type { MovieShowtimesView, ScreeningFormat, ScreeningShowtimeView } from '../api/views.ts'
import { useActiveCustomer } from '../customers/activeCustomerContext.ts'
import { formatTime, formatUsd, isInThePast, screeningFormatLabels } from '../formatting/formatters.ts'
import MoviePoster from './MoviePoster.tsx'

const orderedFormats = Object.keys(screeningFormatLabels) as ScreeningFormat[]

function describeAvailability(screening: ScreeningShowtimeView, hasStarted: boolean): string {
  if (hasStarted) {
    return 'Ya empezó'
  }
  return screening.availableSeats === 0 ? 'Agotada' : `${screening.availableSeats} libres`
}

function ScreeningButton({ screening }: { screening: ScreeningShowtimeView }) {
  const hasStarted = isInThePast(screening.startsAt)

  return (
    <Button
      component={Link}
      to={`/screenings/${screening.screeningId}`}
      variant="outlined"
      disabled={hasStarted || screening.availableSeats === 0}
      sx={{ flexDirection: 'column', minWidth: 112 }}
    >
      <Typography component="span" sx={{ fontWeight: 700 }}>
        {formatTime(screening.startsAt)}
      </Typography>
      <Typography component="span" variant="caption" sx={{ textTransform: 'none' }}>
        {describeAvailability(screening, hasStarted)}
      </Typography>
    </Button>
  )
}

export default function MovieShowtimesCard({ movie }: { movie: MovieShowtimesView }) {
  const { customerId } = useActiveCustomer()
  const loadRating = useCallback(() => fetchMovieRating(movie.movieId), [movie.movieId])
  const { view: ratingSummary, refresh, errorMessage: ratingError } = useRemoteView(loadRating)
  const [selectedScreeningId, setSelectedScreeningId] = useState<number | null>(null)
  const [stars, setStars] = useState<number | null>(4)
  const [errorMessage, setErrorMessage] = useState<string | null>(null)
  const [isSaving, setIsSaving] = useState(false)
  const startedScreenings = movie.screenings.filter((screening) => isInThePast(screening.startsAt))

  const [pendingStars, setPendingStars] = useState<number | null>(null)
  const currentStars = ratingSummary?.ratings.find((rating) => rating.customerId === customerId)?.stars
  const waitingForProjection = pendingStars !== null && pendingStars !== currentStars

  useEffect(() => {
    if (!waitingForProjection) return
    const timer = window.setInterval(refresh, 1500)
    const timeout = window.setTimeout(() => window.clearInterval(timer), 30000)
    return () => {
      window.clearInterval(timer)
      window.clearTimeout(timeout)
    }
  }, [waitingForProjection, refresh, pendingStars])

  async function submitRating() {
    if (selectedScreeningId === null || stars === null) {
      return
    }
    setIsSaving(true)
    setErrorMessage(null)
    try {
      await rateMovie(selectedScreeningId, customerId, stars)
      setPendingStars(stars)
      setSelectedScreeningId(null)
      refresh()
    } catch (error) {
      setErrorMessage(error instanceof Error ? error.message : 'No se pudo guardar la calificación.')
    } finally {
      setIsSaving(false)
    }
  }

  return (
    <Card sx={{ display: 'flex', gap: 2, padding: 2 }}>
      <MoviePoster movieId={movie.movieId} title={movie.title} />
      <Stack spacing={1.5} sx={{ minWidth: 0 }}>
        <Box>
          <Typography variant="h6" component="h2">
            {movie.title}
          </Typography>
          <Typography variant="body2" color="textSecondary">
            {movie.durationInMinutes} min
          </Typography>
          <Chip size="small" label={movie.ageRating} sx={{ marginTop: 0.5 }} />
          <Typography variant="body2" sx={{ marginTop: 1 }}>
            {ratingError ?? (!ratingSummary ? 'Consultando promedio…' : ratingSummary.count
              ? `★ ${ratingSummary.average.toFixed(1)} · ${ratingSummary.count} calificaciones`
              : 'Sin calificaciones todavía')}
          </Typography>
        </Box>
        {waitingForProjection && (
          <Alert severity="info" action={<Button onClick={refresh}>Actualizar</Button>}>
            Calificación guardada. El promedio está pendiente de actualización.
          </Alert>
        )}
        {orderedFormats.map((screeningFormat) => {
          const screenings = movie.screenings.filter((screening) => screening.screeningFormat === screeningFormat)
          return (
            screenings.length > 0 && (
              <Box key={screeningFormat}>
                <Typography variant="subtitle2" color="secondary" sx={{ marginBottom: 0.5 }}>
                  {screeningFormatLabels[screeningFormat]} · {formatUsd(screenings[0].seatPrice)}
                </Typography>
                <Stack direction="row" useFlexGap spacing={1} sx={{ flexWrap: 'wrap' }}>
                  {screenings.map((screening) => (
                    <ScreeningButton key={screening.screeningId} screening={screening} />
                  ))}
                </Stack>
              </Box>
            )
          )
        })}
        {startedScreenings.length > 0 && (
          <Button variant="contained" size="small" onClick={() => {
            setErrorMessage(null)
            setStars(currentStars ?? null)
            setSelectedScreeningId(startedScreenings[0].screeningId)
          }}>
            Calificar película
          </Button>
        )}
      </Stack>
      <Dialog open={selectedScreeningId !== null} onClose={() => setSelectedScreeningId(null)}>
        <DialogTitle>Calificar {movie.title}</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ paddingTop: 1, minWidth: 280 }}>
            {errorMessage && <Alert severity="error">{errorMessage}</Alert>}
            <FormControl fullWidth>
              <InputLabel id={`screening-rating-${movie.movieId}`}>Función vista</InputLabel>
              <Select
                labelId={`screening-rating-${movie.movieId}`}
                label="Función vista"
                value={selectedScreeningId ?? ''}
                onChange={(event) => setSelectedScreeningId(Number(event.target.value))}
              >
                {startedScreenings.map((screening) => (
                  <MenuItem key={screening.screeningId} value={screening.screeningId}>
                    {formatTime(screening.startsAt)} · {screening.auditoriumName}
                  </MenuItem>
                ))}
              </Select>
            </FormControl>
            <Rating value={stars} onChange={(_, value) => setStars(value)} max={5} />
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setSelectedScreeningId(null)}>Cancelar</Button>
          <Button onClick={submitRating} disabled={isSaving || stars === null} variant="contained">
            Guardar calificación
          </Button>
        </DialogActions>
      </Dialog>
    </Card>
  )
}