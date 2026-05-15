import Link from 'next/link';

interface TabNavigationProps {
    activeTab: 'friends' | 'requests' | 'search';
}

export default function TabNavigation({ activeTab }: TabNavigationProps) {
    return (
        <div className="px-4 sm:px-0">
            <div className="sm:hidden">
                <label htmlFor="tabs" className="sr-only">
                    Select a tab
                </label>
                <select
                    id="tabs"
                    name="tabs"
                    className="block w-full rounded-md border-gray-300 focus:border-blue-500 focus:ring-blue-500"
                    defaultValue={activeTab}
                    onChange={(e) => {
                        window.location.href = `/friends${e.target.value === 'friends' ? '' : `/${e.target.value}`}`;
                    }}
                >
                    <option value="friends">My Friends</option>
                    <option value="requests">Friend Requests</option>
                    <option value="search">Find Friends</option>
                </select>
            </div>
            <div className="hidden sm:block">
                <div className="border-b border-gray-200">
                    <nav className="-mb-px flex space-x-8" aria-label="Tabs">
                        <Link
                            href="/friends"
                            className={`${
                                activeTab === 'friends'
                                    ? 'border-blue-500 text-blue-600'
                                    : 'border-transparent text-gray-500 hover:border-gray-300 hover:text-gray-700'
                            } whitespace-nowrap py-4 px-1 border-b-2 font-medium text-sm`}
                        >
                            My Friends
                        </Link>
                        <Link
                            href="/friends/requests"
                            className={`${
                                activeTab === 'requests'
                                    ? 'border-blue-500 text-blue-600'
                                    : 'border-transparent text-gray-500 hover:border-gray-300 hover:text-gray-700'
                            } whitespace-nowrap py-4 px-1 border-b-2 font-medium text-sm`}
                        >
                            Friend Requests
                        </Link>
                        <Link
                            href="/friends/search"
                            className={`${
                                activeTab === 'search'
                                    ? 'border-blue-500 text-blue-600'
                                    : 'border-transparent text-gray-500 hover:border-gray-300 hover:text-gray-700'
                            } whitespace-nowrap py-4 px-1 border-b-2 font-medium text-sm`}
                        >
                            Find Friends
                        </Link>
                    </nav>
                </div>
            </div>
        </div>
    );
}