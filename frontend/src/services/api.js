// =============================================================================
// Starlight Stays & Resorts - Centralized API Service Layer
// Architectural Rule: The frontend communicates ONLY through the API Gateway (Port 8080)
// =============================================================================

const rawGatewayUrl = import.meta.env.VITE_API_GATEWAY_URL;
const API_BASE_URL = (rawGatewayUrl || (import.meta.env.DEV ? 'http://localhost:8080' : '')).replace(/\/+$/, '');

async function request(endpoint, options = {}) {
  const token = localStorage.getItem('starlight_jwt_token');
  const headers = {
    'Content-Type': 'application/json',
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
    ...options.headers,
  };

  const url = `${API_BASE_URL}${endpoint}`;
  try {
    const response = await fetch(url, {
      ...options,
      headers,
    });

    if (!response.ok) {
      const errorData = await response.json().catch(() => ({}));
      const error = new Error(errorData.message || `HTTP ${response.status}: Request failed`);
      error.status = response.status;
      error.error = errorData.error;
      error.validationErrors = errorData.validationErrors;
      throw error;
    }

    // Handle 204 No Content
    if (response.status === 204) {
      return null;
    }

    return response.json();
  } catch (err) {
    if (err.name === 'TypeError' && err.message.includes('fetch')) {
      throw new Error(`Unable to connect to Starlight API Gateway at ${API_BASE_URL}. Ensure all backend microservices are running.`);
    }
    throw err;
  }
}

export const api = {
  // Authentication & Users (user-service via Gateway)
  auth: {
    login: (usernameOrEmail, password) =>
      request('/api/auth/login', {
        method: 'POST',
        body: JSON.stringify({ usernameOrEmail, password }),
      }),

    register: (userData) =>
      request('/api/auth/register', {
        method: 'POST',
        body: JSON.stringify(userData),
      }),

    getProfile: () => request('/api/users/me'),
    getUserById: (id) => request(`/api/users/${id}`),
    getAllUsers: () => request('/api/users'),
  },

  // Properties (room-service via Gateway)
  properties: {
    getAll: (activeOnly = false) =>
      request(`/api/properties${activeOnly ? '?activeOnly=true' : ''}`),
    getById: (id) => request(`/api/properties/${id}`),
    create: (data) =>
      request('/api/properties', {
        method: 'POST',
        body: JSON.stringify(data),
      }),
    update: (id, data) =>
      request(`/api/properties/${id}`, {
        method: 'PUT',
        body: JSON.stringify(data),
      }),
  },

  // Room Types (room-service via Gateway)
  roomTypes: {
    getAll: (propertyId = null) =>
      request(`/api/room-types${propertyId ? `?propertyId=${propertyId}` : ''}`),
    getById: (id) => request(`/api/room-types/${id}`),
    create: (data) =>
      request('/api/room-types', {
        method: 'POST',
        body: JSON.stringify(data),
      }),
  },

  // Physical Rooms (room-service via Gateway)
  rooms: {
    getAll: (params = {}) => {
      const query = new URLSearchParams();
      if (params.propertyId) query.append('propertyId', params.propertyId);
      if (params.roomTypeId) query.append('roomTypeId', params.roomTypeId);
      if (params.status) query.append('status', params.status);
      const qStr = query.toString();
      return request(`/api/rooms${qStr ? `?${qStr}` : ''}`);
    },
    getById: (id) => request(`/api/rooms/${id}`),
    create: (data) =>
      request('/api/rooms', {
        method: 'POST',
        body: JSON.stringify(data),
      }),
    updateStatus: (id, status) =>
      request(`/api/rooms/${id}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ status }),
      }),
  },

  // Reservations & Availability (booking-service via Gateway)
  bookings: {
    create: (bookingData) =>
      request('/api/bookings', {
        method: 'POST',
        body: JSON.stringify(bookingData),
      }),
    getById: (id) => request(`/api/bookings/${id}`),
    getByReference: (reference) => request(`/api/bookings/reference/${reference}`),
    getByUserId: (userId) => request(`/api/bookings/user/${userId}`),
    getAll: () => request('/api/bookings'),
    cancel: (id, reason) =>
      request(`/api/bookings/${id}/cancel${reason ? `?reason=${encodeURIComponent(reason)}` : ''}`, {
        method: 'POST',
      }),
  },

  // Dynamic Room Availability (booking-service via Gateway)
  availability: {
    check: (propertyId, checkInDate, checkOutDate) => {
      const query = new URLSearchParams({
        propertyId: String(propertyId),
        checkInDate,
        checkOutDate,
      });
      return request(`/api/availability?${query.toString()}`);
    },
  },
};
