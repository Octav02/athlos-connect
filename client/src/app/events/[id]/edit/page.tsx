'use client'

import { useState, useEffect } from 'react'
import { useParams, useRouter } from 'next/navigation'
import dynamic from 'next/dynamic'
import { useAuth } from '@/context/AuthContext'
import { eventsApi, EventDto } from '@/lib/api'
import Link from 'next/link'
import { createLogger } from '@/lib/logger'

const logger = createLogger('EditEventPage')

const MapPicker = dynamic(() => import('@/components/MapPicker'), {
    ssr: false,
    loading: () => <div className="h-96 bg-gray-100 animate-pulse rounded-lg" />
})

export default function EditEventPage() {
    const router = useRouter()
    const { id } = useParams()
    const { user } = useAuth()

    const [loading, setLoading] = useState(true)
    const [submitting, setSubmitting] = useState(false)
    const [error, setError] = useState<string | null>(null)
    const [eventId, setEventId] = useState<number | null>(null)

    const [formData, setFormData] = useState<Omit<EventDto, 'id' | 'creatorId' | 'status' | 'createdAt' | 'updatedAt' | 'participantCount'>>({
        title: '',
        description: '',
        activityType: '',
        startTime: '',
        endTime: '',
        capacity: 10,
        locationName: '',
        latitude: 0,
        longitude: 0,
        address: '',
        city: '',
        state: '',
        zipCode: ''
    })

    useEffect(() => {
        const fetchEvent = async () => {
            try {
                setLoading(true)

                if (!id) return

                const eventIdNumber = Array.isArray(id) ? Number(id[0]) : Number(id)
                setEventId(eventIdNumber)

                const response = await eventsApi.getEvent(eventIdNumber)
                const event = response.data

                if (event.creatorId !== user?.id) {
                    setError('You do not have permission to edit this event')
                    return
                }

                const formattedStartTime = event.startTime
                    ? new Date(event.startTime).toISOString().slice(0, 16)
                    : ''

                const formattedEndTime = event.endTime
                    ? new Date(event.endTime).toISOString().slice(0, 16)
                    : ''

                setFormData({
                    title: event.title || '',
                    description: event.description || '',
                    activityType: event.activityType || '',
                    startTime: formattedStartTime,
                    endTime: formattedEndTime,
                    capacity: event.capacity || 10,
                    locationName: event.locationName || '',
                    latitude: event.latitude || 0,
                    longitude: event.longitude || 0,
                    address: event.address || '',
                    city: event.city || '',
                    state: event.state || '',
                    zipCode: event.zipCode || ''
                })
            } catch (err: any) {
                logger.error('Failed to fetch event', err)
                setError('Failed to load event details. Please try again.')
            } finally {
                setLoading(false)
            }
        }

        if (user) {
            fetchEvent()
        }
    }, [id, user])

    const handleChange = (e: React.ChangeEvent<HTMLInputElement | HTMLTextAreaElement | HTMLSelectElement>) => {
        const { name, value } = e.target
        setFormData(prev => ({
            ...prev,
            [name]: name === 'capacity' ? parseInt(value) || 0 : value
        }))
    }

    const handleLocationSelect = (lat: number, lng: number) => {
        setFormData(prev => ({
            ...prev,
            latitude: lat,
            longitude: lng
        }))
    }

    const handleSubmit = async (e: React.FormEvent) => {
        e.preventDefault()
        setSubmitting(true)
        setError(null)

        try {
            if (!formData.title || !formData.activityType || !formData.startTime || !formData.endTime || !formData.locationName) {
                throw new Error('Please fill out all required fields')
            }

            if (!eventId) {
                throw new Error('Event ID is missing')
            }

            const response = await eventsApi.updateEvent(eventId, formData)
            logger.info('Event updated successfully', response.data)

            router.push(`/events/${eventId}`)
        } catch (err: any) {
            logger.error('Failed to update event', err)
            setError(err.message || 'Failed to update event. Please try again.')
        } finally {
            setSubmitting(false)
        }
    }

    if (loading) {
        return (
            <div className="flex justify-center items-center h-96">
                <div className="animate-spin rounded-full h-12 w-12 border-t-2 border-b-2 border-blue-500"></div>
            </div>
        )
    }

    if (error === 'You do not have permission to edit this event') {
        return (
            <div className="container mx-auto py-8 px-4">
                <div className="bg-red-100 border-l-4 border-red-500 text-red-700 p-4 mb-6" role="alert">
                    <p>{error}</p>
                </div>
                <div className="text-center">
                    <Link
                        href={`/events/${eventId}`}
                        className="px-4 py-2 bg-blue-600 text-white rounded-md hover:bg-blue-700"
                    >
                        Return to Event
                    </Link>
                </div>
            </div>
        )
    }

    return (
        <div className="min-h-screen bg-gray-50">
        <div className="container mx-auto py-8 px-4">
            <h1 className="text-2xl font-bold mb-6">Edit Event</h1>

            {error && (
                <div className="bg-red-100 border-l-4 border-red-500 text-red-700 p-4 mb-6" role="alert">
                    <p>{error}</p>
                </div>
            )}

            <form onSubmit={handleSubmit} className="space-y-6">
                {/* Basic Information Card */}
                <div className="bg-white rounded-lg shadow-md p-6">
                    <h2 className="text-lg font-semibold mb-4">Basic Information</h2>

                    <div className="space-y-4">
                        <div>
                            <label htmlFor="title" className="block text-sm font-medium text-gray-700 mb-1">
                                Event Title *
                            </label>
                            <input
                                type="text"
                                id="title"
                                name="title"
                                value={formData.title}
                                onChange={handleChange}
                                className="w-full px-3 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-blue-500 focus:border-blue-500"
                                required
                            />
                        </div>

                        <div>
                            <label htmlFor="description" className="block text-sm font-medium text-gray-700 mb-1">
                                Description
                            </label>
                            <textarea
                                id="description"
                                name="description"
                                value={formData.description}
                                onChange={handleChange}
                                rows={4}
                                className="w-full px-3 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-blue-500 focus:border-blue-500"
                            />
                        </div>

                        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                            <div>
                                <label htmlFor="activityType" className="block text-sm font-medium text-gray-700 mb-1">
                                    Activity Type *
                                </label>
                                <select
                                    id="activityType"
                                    name="activityType"
                                    value={formData.activityType}
                                    onChange={handleChange}
                                    className="w-full px-3 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-blue-500 focus:border-blue-500"
                                    required
                                >
                                    <option value="">Select Activity Type</option>
                                    <option value="BASKETBALL">Basketball</option>
                                    <option value="SOCCER">Soccer</option>
                                    <option value="TENNIS">Tennis</option>
                                    <option value="RUNNING">Running</option>
                                    <option value="CYCLING">Cycling</option>
                                    <option value="YOGA">Yoga</option>
                                    <option value="OTHER">Other</option>
                                </select>
                            </div>

                            <div>
                                <label htmlFor="capacity" className="block text-sm font-medium text-gray-700 mb-1">
                                    Capacity *
                                </label>
                                <input
                                    type="number"
                                    id="capacity"
                                    name="capacity"
                                    value={formData.capacity}
                                    onChange={handleChange}
                                    min="1"
                                    max="1000"
                                    className="w-full px-3 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-blue-500 focus:border-blue-500"
                                    required
                                />
                            </div>
                        </div>
                    </div>
                </div>

                {/* Date and Time Card */}
                <div className="bg-white rounded-lg shadow-md p-6">
                    <h2 className="text-lg font-semibold mb-4">Date and Time</h2>

                    <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                        <div>
                            <label htmlFor="startTime" className="block text-sm font-medium text-gray-700 mb-1">
                                Start Date & Time *
                            </label>
                            <input
                                type="datetime-local"
                                id="startTime"
                                name="startTime"
                                value={formData.startTime}
                                onChange={handleChange}
                                className="w-full px-3 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-blue-500 focus:border-blue-500"
                                required
                            />
                        </div>

                        <div>
                            <label htmlFor="endTime" className="block text-sm font-medium text-gray-700 mb-1">
                                End Date & Time *
                            </label>
                            <input
                                type="datetime-local"
                                id="endTime"
                                name="endTime"
                                value={formData.endTime}
                                onChange={handleChange}
                                className="w-full px-3 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-blue-500 focus:border-blue-500"
                                required
                            />
                        </div>
                    </div>
                </div>

                {/* Location Card */}
                <div className="bg-white rounded-lg shadow-md p-6">
                    <h2 className="text-lg font-semibold mb-4">Location</h2>

                    <div className="space-y-4">
                        <div>
                            <label htmlFor="locationName" className="block text-sm font-medium text-gray-700 mb-1">
                                Location Name *
                            </label>
                            <input
                                type="text"
                                id="locationName"
                                name="locationName"
                                value={formData.locationName}
                                onChange={handleChange}
                                placeholder="e.g., Central Park Basketball Court"
                                className="w-full px-3 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-blue-500 focus:border-blue-500"
                                required
                            />
                        </div>

                        <div>
                            <label className="block text-sm font-medium text-gray-700 mb-1">
                                Select Location on Map *
                            </label>
                            <MapPicker
                                latitude={formData.latitude}
                                longitude={formData.longitude}
                                onLocationSelect={handleLocationSelect}
                                height="400px"
                            />
                        </div>

                        <div>
                            <label htmlFor="address" className="block text-sm font-medium text-gray-700 mb-1">
                                Address
                            </label>
                            <input
                                type="text"
                                id="address"
                                name="address"
                                value={formData.address}
                                onChange={handleChange}
                                placeholder="Street address (optional)"
                                className="w-full px-3 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-blue-500 focus:border-blue-500"
                            />
                        </div>

                        <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
                            <div>
                                <label htmlFor="city" className="block text-sm font-medium text-gray-700 mb-1">
                                    City
                                </label>
                                <input
                                    type="text"
                                    id="city"
                                    name="city"
                                    value={formData.city}
                                    onChange={handleChange}
                                    className="w-full px-3 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-blue-500 focus:border-blue-500"
                                />
                            </div>

                            <div>
                                <label htmlFor="state" className="block text-sm font-medium text-gray-700 mb-1">
                                    State/Region
                                </label>
                                <input
                                    type="text"
                                    id="state"
                                    name="state"
                                    value={formData.state}
                                    onChange={handleChange}
                                    className="w-full px-3 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-blue-500 focus:border-blue-500"
                                />
                            </div>

                            <div>
                                <label htmlFor="zipCode" className="block text-sm font-medium text-gray-700 mb-1">
                                    Zip Code
                                </label>
                                <input
                                    type="text"
                                    id="zipCode"
                                    name="zipCode"
                                    value={formData.zipCode}
                                    onChange={handleChange}
                                    className="w-full px-3 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-blue-500 focus:border-blue-500"
                                />
                            </div>
                        </div>
                    </div>
                </div>

                {/* Form Actions */}
                <div className="flex justify-end space-x-3">
                    <Link
                        href={`/events/${eventId}`}
                        className="px-4 py-2 border border-gray-300 text-gray-700 rounded-md hover:bg-gray-50"
                    >
                        Cancel
                    </Link>
                    <button
                        type="submit"
                        disabled={submitting}
                        className={`px-4 py-2 bg-blue-600 text-white rounded-md hover:bg-blue-700 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-blue-500 ${submitting ? 'opacity-75 cursor-not-allowed' : ''}`}
                    >
                        {submitting ? 'Saving...' : 'Save Changes'}
                    </button>
                </div>
            </form>
        </div>
        </div>
    )
}