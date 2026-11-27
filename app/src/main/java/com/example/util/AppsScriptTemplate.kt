package com.example.util

object AppsScriptTemplate {
    const val DEFAULT_SPREADSHEET_ID = "1Ef0EmYk21mID_3P9Jh4McAsJTsywrUVL2ZK_0ul9IhU"
    const val DEFAULT_SHEET_NAME = "Ledger"

    val CODE_GS: String = """
        const SPREADSHEET_ID = '$DEFAULT_SPREADSHEET_ID';
        const SHEET_NAME = '$DEFAULT_SHEET_NAME';
        const HEADERS = [
          'Date',
          'Age',
          'Customer Code',
          'Customer Name',
          'Type',
          'Account',
          'Payable Amount',
          'Status'
        ];

        function getSheet_(ssId, tabName) {
          const ss = SpreadsheetApp.openById(ssId || SPREADSHEET_ID);
          let sheet = ss.getSheetByName(tabName || SHEET_NAME);
          if (!sheet) {
            sheet = ss.insertSheet(tabName || SHEET_NAME);
          }
          if (sheet.getLastRow() === 0) {
            sheet.appendRow(HEADERS);
          }
          return sheet;
        }

        function jsonOut_(obj) {
          return ContentService
            .createTextOutput(JSON.stringify(obj))
            .setMimeType(ContentService.MimeType.JSON);
        }

        function formatDateCell_(val) {
          if (val instanceof Date) {
            return Utilities.formatDate(val, Session.getScriptTimeZone(), 'yyyy-MM-dd');
          }
          return String(val || '').trim();
        }

        function doGet(e) {
          try {
            const p = (e && e.parameter) || {};
            const sheet = getSheet_(p.spreadsheetId, p.sheetName);
            const lastRow = sheet.getLastRow();
            if (lastRow <= 1) {
              return jsonOut_({ ok: true, records: [] });
            }
            const values = sheet.getRange(2, 1, lastRow - 1, 8).getValues();
            const records = [];
            for (let i = 0; i < values.length; i++) {
              const r = values[i];
              if (r.every(cell => String(cell).trim() === '')) continue;
              records.push({
                rowIndex: i + 2,
                'Date': formatDateCell_(r[0]),
                'Age': Number(r[1]) || 0,
                'Customer Code': String(r[2] || ''),
                'Customer Name': String(r[3] || ''),
                'Type': String(r[4] || 'Payable'),
                'Account': String(r[5] || 'Account Payables'),
                'Payable Amount': Math.abs(Number(r[6]) || 0),
                'Status': String(r[7] || 'Active')
              });
            }
            return jsonOut_({ ok: true, records: records });
          } catch (err) {
            return jsonOut_({ ok: false, error: err.message });
          }
        }

        function doPost(e) {
          try {
            const body = JSON.parse((e && e.postData && e.postData.contents) || '{}');
            const sheet = getSheet_(body.spreadsheetId, body.sheetName);
            const action = body.action || 'append';
            const rec = body.record || {};

            if (action === 'append') {
              sheet.appendRow([
                rec['Date'] || '',
                Number(rec['Age']) || 0,
                rec['Customer Code'] || '',
                rec['Customer Name'] || '',
                rec['Type'] || 'Payable',
                rec['Account'] || 'Account Payables',
                Math.abs(Number(rec['Payable Amount']) || 0),
                rec['Status'] || 'Active'
              ]);
              return jsonOut_({ ok: true, rowIndex: sheet.getLastRow() });
            }

            if (action === 'update') {
              const rowIdx = Number(body.rowIndex);
              if (!rowIdx || rowIdx < 2) throw new Error('Invalid rowIndex');
              sheet.getRange(rowIdx, 1, 1, 8).setValues([[
                rec['Date'] || '',
                Number(rec['Age']) || 0,
                rec['Customer Code'] || '',
                rec['Customer Name'] || '',
                rec['Type'] || 'Payable',
                rec['Account'] || 'Account Payables',
                Math.abs(Number(rec['Payable Amount']) || 0),
                rec['Status'] || 'Active'
              ]]);
              return jsonOut_({ ok: true, rowIndex: rowIdx });
            }

            if (action === 'settle') {
              const rowIdx = Number(body.rowIndex);
              if (!rowIdx || rowIdx < 2) throw new Error('Invalid rowIndex');
              sheet.getRange(rowIdx, 8).setValue('Settled');
              return jsonOut_({ ok: true, rowIndex: rowIdx });
            }

            throw new Error('Unsupported action: ' + action);
          } catch (err) {
            return jsonOut_({ ok: false, error: err.message });
          }
        }
    """.trimIndent()
}
