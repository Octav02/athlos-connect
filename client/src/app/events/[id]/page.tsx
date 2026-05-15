'use client'

import { useState, useEffect } from 'react'
import { useParams, useRouter } from 'next/navigation'
import { useAuth } from '@/context/AuthContext'
import { eventsApi, EventDto, EventParticipantDto } from '@/lib/api'
import Link from 'next/link'
import { createLogger } from '@/lib/logger'

const logger = createLogger('EventDetailPage')

export default function EventDetailPage() {
    const router = useRouter()
    const { id } = useParams()
    const { user } = useAuth()

    const [event, setEvent] = useState<EventDto | null>(null)
    const [participants, setParticipants] = useState<EventParticipantDto[]>([])
    const [isRegistered, setIsRegistered] = useState(false)
    const [isCreator, setIsCreator] = useState(false)
    const [loading, setLoading] = useState(true)
    const [actionLoading, setActionLoading] = useState(false)
    const [error, setError] = useState<string | null>(null)

    useEffect(() => {
        const fetchEventData = async () => {
            try {
                setLoading(true)

                if (!id) return

                const eventId = Array.isArray(id) ? id[0] : id
                const eventResponse = await eventsApi.getEvent(Number(eventId))
                setEvent(eventResponse.data)

                setIsCreator(user?.id === eventResponse.data.creatorId)

                const participantsResponse = await eventsApi.getEventParticipants(Number(eventId))
                setParticipants(participantsResponse.data.content)

                const userRegistered = participantsResponse.data.content.some(
                    participant => participant.userId === user?.id && participant.status === 'REGISTERED'
                )
                setIsRegistered(userRegistered)

            } catch (err: any) {
                logger.error('Failed to fetch event data', err)
                setError('Failed to load event details. Please try again.')
            } finally {
                setLoading(false)
            }
        }

        if (user) {
            fetchEventData()
        }
    }, [id, user])

    const handleRegister = async () => {
        try {
            setActionLoading(true)

            if (!id) return

            const eventId = Array.isArray(id) ? id[0] : id
            await eventsApi.registerForEvent(Number(eventId))

            const participantsResponse = await eventsApi.getEventParticipants(Number(eventId))
            setParticipants(participantsResponse.data.content)
            setIsRegistered(true)
        } catch (err: any) {
            logger.error('Failed to register for event', err)
            setError('Failed to register for this event. Please try again.')
        } finally {
            setActionLoading(false)
        }
    }

    const handleUnregister = async () => {
        try {
            setActionLoading(true)

            if (!id) return

            const eventId = Array.isArray(id) ? id[0] : id
            await eventsApi.unregisterFromEvent(Number(eventId))

            const participantsResponse = await eventsApi.getEventParticipants(Number(eventId))
            setParticipants(participantsResponse.data.content)
            setIsRegistered(false)
        } catch (err: any) {
            logger.error('Failed to unregister from event', err)
            setError('Failed to unregister from this event. Please try again.')
        } finally {
            setActionLoading(false)
        }
    }

    const handleCancelEvent = async () => {
        if (!confirm('Are you sure you want to cancel this event? This action cannot be undone.')) {
            return
        }

        try {
            setActionLoading(true)

            if (!id) return

            const eventId = Array.isArray(id) ? id[0] : id
            await eventsApi.cancelEvent(Number(eventId))

            router.push('/events')
        } catch (err: any) {
            logger.error('Failed to cancel event', err)
            setError('Failed to cancel this event. Please try again.')
        } finally {
            setActionLoading(false)
        }
    }

    if (loading) {
        return (
            <div className="flex justify-center items-center h-96">
                <div className="animate-spin rounded-full h-12 w-12 border-t-2 border-b-2 border-blue-500"></div>
            </div>
        )
    }

    if (!event) {
        return (
            <div className="text-center py-12">
                <p className="text-gray-500">Event not found or has been removed.</p>
                <Link href="/events" className="text-blue-600 hover:underline mt-2 inline-block">
                    Return to Events
                </Link>
            </div>
        )
    }

    const eventDate = new Date(event.startTime)
    const eventEndDate = new Date(event.endTime)
    const isEventPast = eventEndDate < new Date()
    const isEventFull = (participants.filter(p => p.status === 'REGISTERED').length >= event.capacity)

    return (
        <div className="min-h-screen bg-gray-50">
        <div className="container mx-auto py-8 px-4">
            {error && (
                <div className="bg-red-100 border-l-4 border-red-500 text-red-700 p-4 mb-6" role="alert">
                    <p>{error}</p>
                </div>
            )}

            <div className="bg-white shadow-md rounded-lg overflow-hidden">
                <div className="p-6">
                    <div className="flex justify-between items-start">
                        <h1 className="text-3xl font-bold mb-2">{event.title}</h1>
                        <span className="px-3 py-1 bg-blue-100 text-blue-800 rounded-full text-sm font-medium">
              {event.activityType}
            </span>
                    </div>

                    <div className="flex items-center text-gray-600 mb-4">
                        <svg xmlns="http://www.w3.org/2000/svg" className="h-5 w-5 mr-1" viewBox="0 0 20 20" fill="currentColor">
                            <path d="M6 2a1 1 0 00-1 1v1H4a2 2 0 00-2 2v10a2 2 0 002 2h12a2 2 0 002-2V6a2 2 0 00-2-2h-1V3a1 1 0 10-2 0v1H7V3a1 1 0 00-1-1z" />
                        </svg>
                        <span>
              {eventDate.toLocaleDateString()}, {eventDate.toLocaleTimeString([], {hour: '2-digit', minute:'2-digit'})} -
                            {eventEndDate.toLocaleDateString() !== eventDate.toLocaleDateString() ?
                                ` ${eventEndDate.toLocaleDateString()}, ` : ' '}
                            {eventEndDate.toLocaleTimeString([], {hour: '2-digit', minute:'2-digit'})}
            </span>
                    </div>

                    <div className="bg-gray-50 p-4 rounded-lg mb-6">
                        <div className="mb-4">
                            <h3 className="text-lg font-medium mb-2">Location</h3>
                            <div className="flex items-center text-gray-700">
                                <svg xmlns="http://www.w3.org/2000/svg" className="h-5 w-5 mr-2" viewBox="0 0 20 20" fill="currentColor">
                                    <path fillRule="evenodd" d="M5.05 4.05a7 7 0 119.9 9.9L10 18.9l-4.95-4.95a7 7 0 010-9.9zM10 11a2 2 0 100-4 2 2 0 000 4z" clipRule="evenodd" />
                                </svg>
                                <div>
                                    <p className="font-medium">{event.locationName}</p>
                                    {event.address && (
                                        <p>{event.address}{event.city ? `, ${event.city}` : ''}{event.state ? `, ${event.state}` : ''} {event.zipCode}</p>
                                    )}
                                </div>
                            </div>
                        </div>

                        <div>
                            <h3 className="text-lg font-medium mb-2">Details</h3>
                            <p className="text-gray-700 whitespace-pre-line">{event.description || 'No description provided.'}</p>
                        </div>
                    </div>

                    <div className="mb-6">
                        <h3 className="text-lg font-medium mb-3">Participants ({participants.filter(p => p.status === 'REGISTERED').length}/{event.capacity})</h3>
                        {participants.length === 0 ? (
                            <p className="text-gray-500">No participants yet. Be the first to join!</p>
                        ) : (
                            <div className="bg-gray-50 p-4 rounded-lg">
                                <p className="text-gray-600">{participants.filter(p => p.status === 'REGISTERED').length} people registered for this event</p>
                            </div>
                        )}
                    </div>

                    <div className="flex justify-between">
                        <Link
                            href="/events"
                            className="px-4 py-2 border border-gray-300 text-gray-700 rounded-md hover:bg-gray-50"
                        >
                            Back to Events
                        </Link>

                        <div className="space-x-3">
                            {isCreator ? (
                                <>
                                    <button
                                        onClick={handleCancelEvent}
                                        disabled={actionLoading || isEventPast || event.status === 'CANCELLED'}
                                        className={`px-4 py-2 bg-red-600 text-white rounded-md hover:bg-red-700 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-red-500 ${(actionLoading || isEventPast || event.status === 'CANCELLED') ? 'opacity-50 cursor-not-allowed' : ''}`}
                                    >
                                        {event.status === 'CANCELLED' ? 'Cancelled' : 'Cancel Event'}
                                    </button>
                                    <Link
                                        href={`/events/${event.id}/edit`}
                                        className={`px-4 py-2 bg-blue-600 text-white rounded-md hover:bg-blue-700 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-blue-500 ${(isEventPast || event.status === 'CANCELLED') ? 'opacity-50 cursor-not-allowed pointer-events-none' : ''}`}
                                    >
                                        Edit Event
                                    </Link>
                                </>
                            ) : (
                                <>
                                    {isRegistered ? (
                                        <button
                                            onClick={handleUnregister}
                                            disabled={actionLoading || isEventPast || event.status === 'CANCELLED'}
                                            className={`px-4 py-2 bg-red-600 text-white rounded-md hover:bg-red-700 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-red-500 ${(actionLoading || isEventPast || event.status === 'CANCELLED') ? 'opacity-50 cursor-not-allowed' : ''}`}
                                        >
                                            {actionLoading ? 'Processing...' : 'Unregister'}
                                        </button>
                                    ) : (
                                        <button
                                            onClick={handleRegister}
                                            disabled={actionLoading || isEventPast || isEventFull || event.status === 'CANCELLED'}
                                            className={`px-4 py-2 bg-blue-600 text-white rounded-md hover:bg-blue-700 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-blue-500 ${(actionLoading || isEventPast || isEventFull || event.status === 'CANCELLED') ? 'opacity-50 cursor-not-allowed' : ''}`}
                                        >
                                            {actionLoading ? 'Processing...' : isEventFull ? 'Event Full' : 'Register'}
                                        </button>
                                    )}
                                </>
                            )}
                        </div>
                    </div>
                </div>
            </div>
        </div>
        </div>
    )
}