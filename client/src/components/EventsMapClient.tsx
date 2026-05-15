'use client'

import { useState, useEffect, useRef } from 'react'
import L from 'leaflet'
import 'leaflet/dist/leaflet.css'
import { eventsApi, EventDto } from '@/lib/api'
import { createLogger } from '@/lib/logger'

const logger = createLogger('EventsMapClient')

delete (L.Icon.Default.prototype as any)._getIconUrl
L.Icon.Default.mergeOptions({
    iconRetinaUrl: 'https://unpkg.com/leaflet@1.7.1/dist/images/marker-icon-2x.png',
    iconUrl:      'https://unpkg.com/leaflet@1.7.1/dist/images/marker-icon.png',
    shadowUrl:    'https://unpkg.com/leaflet@1.7.1/dist/images/marker-shadow.png',
})

const getMarkerIcon = (activityType: string) => {
    const colors: Record<string,string> = {
        BASKETBALL: '#FFA500',
        SOCCER:     '#008000',
        TENNIS:     '#FFFF00',
        RUNNING:    '#FF0000',
        CYCLING:    '#0000FF',
        YOGA:       '#9370DB',
        OTHER:      '#808080'
    }
    const color = colors[activityType] || colors.OTHER

    return new L.Icon({
        iconUrl: `data:image/svg+xml;base64,${btoa(`
      <svg xmlns="http://www.w3.org/2000/svg" width="25" height="41" viewBox="0 0 25 41">
        <path fill="${color}" stroke="#000" stroke-width="1"
          d="M12.5 0C5.6 0 0 5.6 0 12.5c0 2.9 1 5.5 2.6 7.6L12.5 41l9.9-20.9
             c1.6-2.1 2.6-4.7 2.6-7.6C25 5.6 19.4 0 12.5 0zm0 17c-2.5 0-4.5-2-4.5-4.5
             s2-4.5 4.5-4.5 4.5 2 4.5 4.5-2 4.5-4.5 4.5z"/>
      </svg>
    `)}`,
        iconSize:   [25, 41],
        iconAnchor: [12, 41],
        popupAnchor:[1, -34],
    })
}

interface Props {
    filterActivity: string
}

export default function EventsMapClient({ filterActivity }: Props) {
    const mapContainer = useRef<HTMLDivElement>(null)
    const mapRef       = useRef<L.Map|null>(null)
    const [events, setEvents]           = useState<EventDto[]>([])
    const [loading, setLoading]         = useState(true)
    const [selectedEvent, setSelectedEvent] = useState<EventDto|null>(null)

    useEffect(() => {
        const fetchAll = async () => {
            try {
                setLoading(true)
                const res = await eventsApi.getEvents(0, 100)
                setEvents(res.data.content)
            } catch (err) {
                logger.error('Failed to fetch events', err)
            } finally {
                setLoading(false)
            }
        }
        fetchAll()
    }, [])

    useEffect(() => {
        if (!mapContainer.current || !events.length) return

        if (!mapRef.current) {
            const map = L.map(mapContainer.current).setView([40.7128, -74.0060], 10)
            L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
                attribution: '&copy; OpenStreetMap contributors'
            }).addTo(map)
            mapRef.current = map
        }

        mapRef.current.eachLayer(layer => {
            if (layer instanceof L.Marker) mapRef.current?.removeLayer(layer)
        })

        const filtered = filterActivity === 'ALL'
            ? events
            : events.filter(e => e.activityType === filterActivity)

        const bounds = L.latLngBounds([])

        filtered.forEach(ev => {
            const marker = L.marker([ev.latitude, ev.longitude], {
                icon: getMarkerIcon(ev.activityType)
            })
            marker.on('click', () => setSelectedEvent(ev))

            const popup = `
        <div class="p-2">
          <h3 class="font-bold text-lg">${ev.title}</h3>
          <p class="text-sm text-gray-600">${ev.activityType}</p>
          <p class="text-sm">${new Date(ev.startTime).toLocaleDateString()}</p>
          <p class="text-sm">${ev.locationName}</p>
        </div>
      `
            marker.bindPopup(popup).addTo(mapRef.current!)
            bounds.extend([ev.latitude, ev.longitude])
        })

        if (filtered.length > 0) {
            mapRef.current.fitBounds(bounds, { padding: [50,50] })
        }
    }, [events, filterActivity])

    return (
        <>
            {loading && (
                <div className="absolute inset-0 flex items-center justify-center bg-gray-100">
                    <div className="animate-spin rounded-full h-12 w-12 border-t-2 border-b-2 border-blue-500" />
                </div>
            )}

            <div ref={mapContainer} className="h-full w-full" />

            {selectedEvent && (
                <div className="absolute top-4 right-4 bg-white rounded-lg shadow-lg p-6 w-96 max-h-[calc(100vh-8rem)] overflow-y-auto">
                    <div className="flex justify-between items-start mb-4">
                        <h2 className="text-xl font-bold">{selectedEvent.title}</h2>
                        <button onClick={() => setSelectedEvent(null)}
                                className="text-gray-400 hover:text-gray-600">
                            <svg xmlns="http://www.w3.org/2000/svg"
                                 className="h-6 w-6" fill="none"
                                 viewBox="0 0 24 24" stroke="currentColor">
                                <path strokeLinecap="round" strokeLinejoin="round"
                                      strokeWidth={2} d="M6 18L18 6M6 6l12 12" />
                            </svg>
                        </button>
                    </div>
                </div>
            )}
        </>
    )
}
