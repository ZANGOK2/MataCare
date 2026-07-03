import { createSlice, createAsyncThunk } from '@reduxjs/toolkit';
import { getDatabase } from '../../db/schema';

/**
 * Thunk to fetch cycle logs from the SQLite database.
 * If no logs exist, it correctly returns an empty array `[]` instead of null.
 */
export const fetchCycleLogs = createAsyncThunk(
  'cycle/fetchCycleLogs',
  async (_, { rejectWithValue }) => {
    try {
      const db = getDatabase();
      const [results] = await db.executeSql(
        "SELECT id, start_date, end_date, cycle_length, period_length, symptoms, updated_at FROM cycle_logs ORDER BY start_date DESC;"
      );
      
      const logs = [];
      for (let i = 0; i < results.rows.length; i++) {
        const item = results.rows.item(i);
        logs.push({
          id: item.id,
          startDate: item.start_date,
          endDate: item.end_date,
          cycleLength: item.cycle_length,
          periodLength: item.period_length,
          symptoms: item.symptoms ? JSON.parse(item.symptoms) : [],
          updatedAt: item.updated_at,
        });
      }
      return logs;
    } catch (error) {
      console.error("Async thunk fetchCycleLogs failed:", error);
      return rejectWithValue(error.message || "Failed to fetch cycle logs from SQLite database.");
    }
  }
);

/**
 * Thunk to save or update a cycle log in the database.
 * Resolves or rejects securely without corrupting application state.
 */
export const saveCycleLog = createAsyncThunk(
  'cycle/saveCycleLog',
  async (log, { rejectWithValue }) => {
    try {
      const db = getDatabase();
      const { id, startDate, endDate, cycleLength, periodLength, symptoms, updatedAt } = log;
      const symptomsJson = JSON.stringify(symptoms || []);
      const timestamp = updatedAt || Date.now();

      await db.executeSql(
        `INSERT OR REPLACE INTO cycle_logs (id, start_date, end_date, cycle_length, period_length, symptoms, updated_at) 
         VALUES (?, ?, ?, ?, ?, ?, ?);`,
        [id, startDate, endDate, cycleLength, periodLength, symptomsJson, timestamp]
      );

      return {
        id,
        startDate,
        endDate,
        cycleLength,
        periodLength,
        symptoms: symptoms || [],
        updatedAt: timestamp,
      };
    } catch (error) {
      console.error("Async thunk saveCycleLog failed:", error);
      return rejectWithValue(error.message || "Failed to save or replace cycle log in database.");
    }
  }
);

const cycleSlice = createSlice({
  name: 'cycle',
  initialState: {
    logs: [],
    status: 'idle', // 'idle' | 'loading' | 'succeeded' | 'failed'
    error: null,
  },
  reducers: {},
  extraReducers: (builder) => {
    builder
      .addCase(fetchCycleLogs.pending, (state) => {
        state.status = 'loading';
        state.error = null;
      })
      .addCase(fetchCycleLogs.fulfilled, (state, action) => {
        state.status = 'succeeded';
        state.logs = action.payload;
      })
      .addCase(fetchCycleLogs.rejected, (state, action) => {
        state.status = 'failed';
        state.error = action.payload;
        state.logs = []; // Strict instruction: returns empty array [] on failure
      })
      .addCase(saveCycleLog.pending, (state) => {
        state.status = 'loading';
        state.error = null;
      })
      .addCase(saveCycleLog.fulfilled, (state, action) => {
        state.status = 'succeeded';
        const index = state.logs.findIndex((log) => log.id === action.payload.id);
        if (index !== -1) {
          state.logs[index] = action.payload;
        } else {
          state.logs.unshift(action.payload);
        }
      })
      .addCase(saveCycleLog.rejected, (state, action) => {
        state.status = 'failed';
        state.error = action.payload;
      });
  },
});

export default cycleSlice.reducer;
