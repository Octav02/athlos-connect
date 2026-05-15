'use client'

import { useEffect, useRef, useState } from 'react'
import L from 'leaflet'
import 'leaflet/dist/leaflet.css'

delete (L.Icon.Default.prototype as any)._getIconUrl
L.Icon.Default.mergeOptions({
    iconRetinaUrl: 'https://unpkg.com/leaflet@1.7.1/dist/images/marker-icon-2x.png',
    iconUrl: 'https://unpkg.com/leaflet@1.7.1/dist/images/marker-icon.png',
    shadowUrl: 'https://unpkg.com/leaflet@1.7.1/dist/images/marker-shadow.png',
})

interface MapPickerProps {
    latitude: number
    longitude: number
    onLocationSelect: (lat: number, lng: number) => void
    height?: string
}

export default function MapPicker({ latitude, longitude, onLocationSelect, height = '400px' }: MapPickerProps) {
    const mapContainer = useRef<HTMLDivElement>(null)
    const mapRef = useRef<L.Map | null>(null)
    const markerRef = useRef<L.Marker | null>(null)
    const [address, setAddress] = useState<string>('')

    useEffect(() => {
        if (!mapContainer.current || mapRef.current) return

        const map = L.map(mapContainer.current).setView([latitude, longitude], 13)
        mapRef.current = map

        L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
            attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
        }).addTo(map)

        const marker = L.marker([latitude, longitude], { draggable: true }).addTo(map)
        markerRef.current = marker

        marker.on('dragend', () => {
            const position = marker.getLatLng()
            onLocationSelect(position.lat, position.lng)
            reverseGeocode(position.lat, position.lng)
        })

        map.on('click', (e: L.LeafletMouseEvent) => {
            const { lat, lng } = e.latlng
            marker.setLatLng([lat, lng])
            onLocationSelect(lat, lng)
            reverseGeocode(lat, lng)
        })

        reverseGeocode(latitude, longitude)

        return () => {
            map.remove()
            mapRef.current = null
            markerRef.current = null
        }
    }, [])

    useEffect(() => {
        if (markerRef.current && mapRef.current) {
            markerRef.current.setLatLng([latitude, longitude])
            mapRef.current.setView([latitude, longitude], 13)
            reverseGeocode(latitude, longitude)
        }
    }, [latitude, longitude])

    const reverseGeocode = async (lat: number, lng: number) => {
        try {
            const response = await fetch(
                `https://nominatim.openstreetmap.org/reverse?format=json&lat=${lat}&lon=${lng}`
            )
            const data = await response.json()
            setAddress(data.display_name || 'Unknown location')
        } catch (error) {
            console.error('Error reverse geocoding:', error)
            setAddress('Unknown location')
        }
    }

    const handleSearch = async (query: string) => {
        if (!query.trim()) return

        try {
            const response = await fetch(
                `https://nominatim.openstreetmap.org/search?format=json&q=${encodeURIComponent(query)}&limit=1`
            )
            const data = await response.json()

            if (data.length > 0) {
                const { lat, lon } = data[0]
                const latitude = parseFloat(lat)
                const longitude = parseFloat(lon)

                if (markerRef.current && mapRef.current) {
                    markerRef.current.setLatLng([latitude, longitude])
                    mapRef.current.setView([latitude, longitude], 13)
                    onLocationSelect(latitude, longitude)
                    setAddress(data[0].display_name)
                }
            }
        } catch (error) {
            console.error('Error searching location:', error)
        }
    }

    return (
        <div className="space-y-2">
            <div className="flex gap-2">
                <input
                    type="text"
                    placeholder="Search for a location..."
                    className="flex-1 px-3 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-blue-500 focus:border-blue-500"
                    onKeyDown={(e) => {
                        if (e.key === 'Enter') {
                            handleSearch(e.currentTarget.value)
                        }
                    }}
                />
                <button
                    type="button"
                    onClick={() => {
                        const input = document.querySelector('input[placeholder="Search for a location..."]') as HTMLInputElement
                        if (input) handleSearch(input.value)
                    }}
                    className="px-4 py-2 bg-blue-600 text-white rounded-md hover:bg-blue-700"
                >
                    Search
                </button>
            </div>

            <div ref={mapContainer} style={{ height }} className="rounded-lg border border-gray-300" />

            <div className="text-sm text-gray-600">
                <p><strong>Selected location:</strong> {address}</p>
                <p><strong>Coordinates:</strong> {latitude.toFixed(6)}, {longitude.toFixed(6)}</p>
                <p className="text-xs mt-1">Click on the map or drag the marker to select a location</p>
            </div>
        </div>
    )
}