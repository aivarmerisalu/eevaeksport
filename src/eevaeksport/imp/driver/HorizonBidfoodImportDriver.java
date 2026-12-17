package eevaeksport.imp.driver;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Calendar;
import java.util.Enumeration;
import java.util.Hashtable;
import java.util.TreeMap;
import java.util.Vector;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

import org.apache.http.HttpResponse;
import org.apache.http.ParseException;
import org.apache.http.auth.AuthScope;
import org.apache.http.auth.Credentials;
import org.apache.http.auth.UsernamePasswordCredentials;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.conn.ClientConnectionManager;
import org.apache.http.conn.scheme.PlainSocketFactory;
import org.apache.http.conn.scheme.Scheme;
import org.apache.http.conn.scheme.SchemeRegistry;
import org.apache.http.conn.ssl.SSLSocketFactory;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.DefaultHttpClient;
import org.apache.http.impl.conn.SingleClientConnManager;
import org.apache.http.params.BasicHttpParams;
import org.apache.http.util.EntityUtils;
import org.apache.log4j.Category;
import org.apache.log4j.PropertyConfigurator;

import eevaeksport.Agent;
import eevaeksport.Customer;
import eevaeksport.imp.ImportPanel;
import eevaeksport.imp.Order;
import eevaeksport.imp.OrderLine;
import eevaeksport.util.Converter;

/**
 * Title:        Eeva eksport
 * Description:
 * Copyright:    Copyright (c) 2002
 * Company:
 * @author Tarmo Tubro
 * @version 1.0
 */

public class HorizonBidfoodImportDriver extends AbstractImportDriver{

  static Category log = Category.getInstance(IceAxaImportDriver.class.getName());

  public HorizonBidfoodImportDriver(ImportPanel parent) {
    this.parent = parent;
    PropertyConfigurator.configure("log4j.properties");
    String databaseDriverName = "sun.jdbc.odbc.JdbcOdbcDriver";
   
    try {
      Class.forName(databaseDriverName).newInstance();
    } catch (Exception e){
       parent.showError(e);
    }
    
      loadSignatures();
  }

    

	private Vector signatures = new Vector();

	private void loadSignatures(){
		
try{		
		File f = new File("signatures.vec");
		Calendar ss = Calendar.getInstance();
		
		if (f.exists() && f.lastModified() < ss.getTimeInMillis() - 3600000) {// kui on yle tunni vana siis maha 
			f.delete();
			signatures = new Vector();
		} else {
			signatures = (Vector) readObject("signatures.vec");
		}

		
	} catch (Exception e) {
		signatures = new Vector();
	}

	}

		
	   public static Object readObject(String s) throws IOException,
       ClassNotFoundException, IOException {
     Object obj = null;
     File f = new File(s);
     if (f.exists()){
       ObjectInputStream ois = new ObjectInputStream(new FileInputStream(s));
       obj = ois.readObject();
       ois.close();
     }
     return obj;
   }

	
  
  public String getImportFile(){
	    return parent.getProps().getProperty("imp.read");
	  }

  
  public String identifyCustomer(String id,String regnr)  {
    return null;
  }


  
  public String identifyProduct(String ean, String prodID) throws SQLException{ 	  
    return null;
}
  

	
  
  
  public void makeOrder(Order order) throws SQLException{
       counter = 0;
       
       if (signatures == null){
    	   signatures = new Vector();
       }
       		  String signature = order.getSignature();
    			  if(signatures.contains(signature)){
    				  this.trouble = "REPRETATING ORDER agent :" + order.getAgent() + " customer :" 
    			  + Converter.deCode(order.getCompany()) ;
    			  }else{
    				  makeOutput(order);  
        			 // signatures.add(signature);
        			  this.trouble = null;
        		  }
    	
       try {
		saveObject(signatures, "signatures.vec");
	} catch (IOException e) {
		e.printStackTrace();
	}
  }
  
  
  public static void saveObject(Object obj, String file) throws IOException {
		ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(file));
		oos.writeObject(obj);
		oos.close();
	}
  
		
  private String getDateNiceString(Calendar cal){
	    StringBuffer sb = new StringBuffer();
	    String year =   cal.get(Calendar.YEAR) + "";
	    String month = String.valueOf(cal.get(Calendar.MONTH) + 1);
	    String day = String.valueOf(cal.get(Calendar.DAY_OF_MONTH));
	    String hour = String.valueOf(cal.get(Calendar.HOUR_OF_DAY));
	  
	 
	   sb.append(  year + "-");
	    if (month.length() == 1){
		     sb.append("0");
		   }
		     sb.append(month  + "-");
	    
	    if (day.length() == 1){
	      sb.append("0");
	    }
	     sb.append(day);
	  //28.06.2010 20:00:33Y-m-d\TH:i:s n2002-05-30T09:00:00
	   
	     if (hour.length() == 1){
		      hour = "0" + hour ;
		    }
	    /* sb.append("T" +hour + ":");

	     if (minute.length() == 1){
		      sb.append("0");
		    }
	     sb.append(minute + ":");
	     if (second.length() == 1){
		      sb.append("0");
		    }
	     sb.append(second);*/
	     
	    return sb.toString();
	  }
  
  
  private String getWebold(String req, String req2) throws ParseException, IOException{
	  HttpResponse response = null;
	  try{
		String   weburl = parent.getProps().getProperty("wsdl.url");
		  
		  DefaultHttpClient httpClient = new DefaultHttpClient();
		  Credentials defaultcreds = new UsernamePasswordCredentials(parent.getProps().getProperty("wsdl.user"),  parent.getProps().getProperty("wsdl.pass"));
		  httpClient.getCredentialsProvider().setCredentials(
                   AuthScope.ANY, defaultcreds);
		  HttpPost postRequest = new HttpPost(weburl);
		  StringEntity input = new StringEntity(req);
		  input.setContentType("application/xml");
		  postRequest.setEntity(input);
		  response = httpClient.execute(postRequest);	  
	  }catch(Exception e){
		  trouble = "NOT IMPORTED ORDER \n" + req2;
		  e.printStackTrace();
	  }
	  return  EntityUtils.toString(response.getEntity());
  }
	
  
  private String getWeb(String req, String req2)
	        throws ParseException, IOException {

	    HttpResponse response = null;
	    DefaultHttpClient httpClient = null;
		String   weburl = parent.getProps().getProperty("wsdl.url");
		  
			    try {
	        System.out.println("weburl " + weburl);

	        // Trust all SSL certificates (TEMPORARY TESTING ONLY)
	        SSLContext sslContext = SSLContext.getInstance("TLS");

	        sslContext.init(
	            null,
	            new TrustManager[] {
	                new X509TrustManager() {
	                    public X509Certificate[] getAcceptedIssuers() {
	                        return new X509Certificate[0];
	                    }

	                    public void checkClientTrusted(
	                            X509Certificate[] certs, String authType) {
	                    }

	                    public void checkServerTrusted(
	                            X509Certificate[] certs, String authType) {
	                    }
	                }
	            },
	            new SecureRandom()
	        );

	        SSLSocketFactory sslSocketFactory =
	            new SSLSocketFactory(sslContext);

	        sslSocketFactory.setHostnameVerifier(
	            SSLSocketFactory.ALLOW_ALL_HOSTNAME_VERIFIER
	        );

	        SchemeRegistry schemeRegistry = new SchemeRegistry();

	        schemeRegistry.register(
	            new Scheme("https", 443, sslSocketFactory)
	        );

	        schemeRegistry.register(
	            new Scheme("http", 80, PlainSocketFactory.getSocketFactory())
	        );

	        ClientConnectionManager connectionManager =
	            new SingleClientConnManager(
	                new BasicHttpParams(),
	                schemeRegistry
	            );

	        httpClient = new DefaultHttpClient(connectionManager);

	     Credentials defaultcreds = new UsernamePasswordCredentials(parent.getProps().getProperty("wsdl.user"),  parent.getProps().getProperty("wsdl.pass"));
	    	
	        httpClient.getCredentialsProvider().setCredentials(
	            AuthScope.ANY, defaultcreds
	        );

	       
	        HttpPost postRequest = new HttpPost(weburl);
	        StringEntity input = new StringEntity(req, "UTF-8");
	        input.setContentType("application/xml");
	        postRequest.setEntity(input);
	        response = httpClient.execute(postRequest);
	        return EntityUtils.toString(response.getEntity(), "UTF-8");

	    } catch (Exception e) {
	        trouble = "NOT IMPORTED ORDER \n" + req2;
	        e.printStackTrace();
	        throw new IOException("API request failed", e);

	    } finally {
	        if (httpClient != null) {
	            httpClient.getConnectionManager().shutdown();
	        }
	    }
	}



  private String getWebConfirm(String xml, String shipdate) throws ParseException, IOException{
	  HttpResponse response = null;
	  try{
		String   weburl = parent.getProps().getProperty("wsdl.urlconf");
		  
		//System.out.println("xml " + xml);
		
		String ordNum = "";

// Match the digits after the final slash inside the href tag
Pattern pattern = Pattern.compile("<href>.*/(\\d+)</href>");
Matcher matcher = pattern.matcher(xml);

if (matcher.find()) {
	ordNum = matcher.group(1);
    System.out.println("Order Number: " + ordNum ); 
}

String aa = "<resource><pkOrder>" + ordNum + "</pkOrder><accDate>" + shipdate + "</accDate></resource>";		
System.out.println("Order Numbe0r: " + aa ); 




DefaultHttpClient httpClient = null;
	    
    System.out.println("weburl " + weburl);
    // Trust all SSL certificates (TEMPORARY TESTING ONLY)
    SSLContext sslContext = SSLContext.getInstance("TLS");

    sslContext.init(
        null,
        new TrustManager[] {
            new X509TrustManager() {
                public X509Certificate[] getAcceptedIssuers() {
                    return new X509Certificate[0];
                }

                public void checkClientTrusted(
                        X509Certificate[] certs, String authType) {
                }

                public void checkServerTrusted(
                        X509Certificate[] certs, String authType) {
                }
            }
        },
        new SecureRandom()
    );

    SSLSocketFactory sslSocketFactory =
        new SSLSocketFactory(sslContext);

    sslSocketFactory.setHostnameVerifier(
        SSLSocketFactory.ALLOW_ALL_HOSTNAME_VERIFIER
    );

    SchemeRegistry schemeRegistry = new SchemeRegistry();

    schemeRegistry.register(
        new Scheme("https", 443, sslSocketFactory)
    );

    schemeRegistry.register(
        new Scheme("http", 80, PlainSocketFactory.getSocketFactory())
    );

    ClientConnectionManager connectionManager =
        new SingleClientConnManager(
            new BasicHttpParams(),
            schemeRegistry
        );

    httpClient = new DefaultHttpClient(connectionManager);



		//  DefaultHttpClient httpClient = new DefaultHttpClient();
		  Credentials defaultcreds = new UsernamePasswordCredentials(parent.getProps().getProperty("wsdl.user"),  parent.getProps().getProperty("wsdl.pass"));
		  httpClient.getCredentialsProvider().setCredentials(
                   AuthScope.ANY, defaultcreds);
		  HttpPost postRequest = new HttpPost(weburl);
		  StringEntity input = new StringEntity(aa);
		  input.setContentType("application/xml");
		  postRequest.setEntity(input);
		  response = httpClient.execute(postRequest);	  
	  }catch(Exception e){
		  trouble = "NO conformation \n" + xml;
		  e.printStackTrace();
	  }
	  return  EntityUtils.toString(response.getEntity());
  }
  

 private boolean isToday(Calendar cal){
	  Calendar cc = Calendar.getInstance();
	  if(cc.get(Calendar.DAY_OF_YEAR) == cal.get(Calendar.DAY_OF_YEAR)){
		  return true;
	  }
	  return false;
 }
 
 
 private Connection getNewConnection() throws SQLException{
	    return DriverManager.getConnection(parent.getProps().getProperty("dsn.url"), parent.getProps().getProperty("dsn.user"), parent.getProps().getProperty("dsn.pass"));
	  }

 
 public Customer getCustId(String kood) throws SQLException {

	    Connection con = getNewConnection();
	  	
	    String cmd = "SELECT  K.PK_KLIENTS AS id, K.KODS AS kood, K.NOSAUK AS nimi FROM   BIDFLV7991.DKLIENTS K " +
	  			" WHERE K.KODS = '" +kood+"'" ;  

	  	Statement st = con.createStatement();
	    ResultSet rs = st.executeQuery(cmd);
	    Customer liik = null;
	    if (rs.next()) {
	        liik = new Customer(rs.getString("id").trim());
	        String name = rs.getString("nimi").trim();
	        liik.setName(name);
	      }
	    rs.close();
	    st.close();
	    con.close();
	    return liik;
	}


 public String getCustContrID(String kood , String id)  {
	 String liik = null;
	 
	 try {
	 Connection con = getNewConnection();
	  	
	    String cmd =  " select a.pk_lig as id  FROM BIDFLV7991.DKLIENTS K LEFT JOIN BIDFLV7991.NADRESES A ON A.PK_KLIENTS = K.PK_KLIENTS \r\n" + 
	    		"	        			    where A.LEG_ADR = 2 and a.PK_LIG != '' and K.Kods = '" + kood+ "' and PK_ADRESE=" + id; 
          System.out.println(cmd);
	  	Statement st = con.createStatement();
	    ResultSet rs = st.executeQuery(cmd);
	   
	    if (rs.next()) {
	        liik = rs.getString("id");
	      }
	    rs.close();
	    st.close();
	    con.close();
	 } catch(Exception e) {e.printStackTrace();}
	    
	    return liik;
	}
 
 public String getProdId(String kood) throws SQLException {

	    Connection con = getNewConnection();
	    

	  	
	    String cmd = "SELECT PK_NOM AS id FROM   BIDFLV7991.NNOM t " +
	  			" WHERE t.KODS = '" +Converter.deCode(kood)+"'" ;  

	  	Statement st = con.createStatement();
	    ResultSet rs = st.executeQuery(cmd);
	    String liik = null;
	    if (rs.next()) {
	      liik = rs.getString("id").trim();
	      }
	    rs.close();
	    st.close();
	    con.close();
	    return liik;
	}
  
  
  private void makeOutput(Order order){
	//  Hashtable pandikas =  new Hashtable();
	
	/* // TreeMap pants = null;
	try {
		//pants = getPandiPakend();
	//	System.out.println("pants " + pants.size());
	} catch (SQLException e1) {
		// TODO Auto-generated catch block
		e1.printStackTrace();
	}*/
	 	try {
	 		
	 	
	 	
	 		String comm = "";
	 		if(order.getInfo() != null && order.getInfo().trim().length() >0){
	 			comm =  order.getInfo() ;
	 		}
	 	//	System.out.println("Comment " + comm);
			
	 		String doknr = order.getDokNr();
	 		 Calendar  shipDate = order.getShipCal();

	 		  Calendar cal = Calendar.getInstance();
	            if(isToday(shipDate)){
	            	 	if(shipDate.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY){
	   	            		shipDate.add(Calendar.DATE, 2);
	   	            	}else{
	   	            		shipDate.add(Calendar.DATE, 1);
	   	            	}
	   	             	
	            }
	         
		           if(cal.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY){
		        	   cal.add(Calendar.DATE , 2);
		           }else{
		        	   cal.add(Calendar.DATE , 1);
		           }
		                   	    
		           
		           if(order.isShipDateUsed()) {
		        	   cal = shipDate;
		           }
		           
		           
		        String cukood =  Converter.deCode(order.getCompany());
		        String adid = null;
		        if(cukood.indexOf("_")!= -1){
		        	adid =  escape(cukood.substring(cukood.lastIndexOf("_")+1));
		        	cukood = escape(cukood.substring(0,cukood.lastIndexOf("_")));
			    }
		           
		        
		        String contr = getCustContrID(cukood , adid);
		        if(contr != null) {
		        System.out.println("Contract ID " + contr + " " + cukood + " " + adid);
		           Customer cuid = getCustId(cukood);
		
		           String aadr = "<NdmPvzAddition>";
		           if(adid != null){
		        	   aadr =  " <NdmPvzAddition>";
		           }
		         
		           String agg = order.getAgent();
		        
		           String  order_xml = "<resource> <description>Merisoft Order</description>" +
		           "<entity xsi:schemaLocation=\"TNdmPvzSale.xsd TNdmPvzSale.xsd\" xmlns=\"TNdmPvzSale.xsd\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\">" +
	 		    "   <PK_DOKT> " +
        " <href>/rest/TLgPiepDBL/template/576</href> " +
        " <title>NPMERI : Order Merisoft</title> " +
        " </PK_DOKT>" +
        " <PAMV_ID>2711</PAMV_ID> "  +  
        " <PK_IESTADE><href>/rest/TdmDIestadeBL/1</href></PK_IESTADE>" +
        " <PK_R_ES><href>/rest/TDdmSaviRek/7092</href></PK_R_ES> " + 
        " <PK_KLIENTS><href>/rest/TDdmCustomer/" + cuid.getID() + "</href></PK_KLIENTS> "+   
        " <DAT_DOK>" + getDateNiceString(Calendar.getInstance()) + "</DAT_DOK>" + //getDateNiceString(Calendar.getInstance())
        " <NEED_DATE>" + getDateNiceString(cal) + "</NEED_DATE>" + 
        " <PK_PARD><href>/rest/TNdmPard/" + agg + "</href></PK_PARD>" + 
        " <PK_VAL> <href>/rest/TsdmValName/1</href><title>EUR</title></PK_VAL><PAMAT>TextOnAccount</PAMAT><TIPS>1</TIPS>" +
        " <PK_PROJ><href>/rest/TdmProject/3</href><title>V : Visi projekti</title></PK_PROJ>" +
        " <PK_ADRESE><href>/rest/TNdmAdr/" + adid + "</href></PK_ADRESE> " +
       aadr +   
        " <PVN_TIPS>0</PVN_TIPS> " +
		" <PK_NDARAPR><href>/rest/TdmNDarAprBL/1</href></PK_NDARAPR></NdmPvzAddition>" +
		" <PK_LIG><href>/rest/TdmKlLigumiBL/" + contr + "</href></PK_LIG><PK_NOL><href>/rest/TNdmNol/4</href></PK_NOL><NOTES>" + comm + "</NOTES>";
      
      
      order_xml = order_xml + "<LgPiepRows>";

	     	 Vector lines = order.getOrderLines();
		      for (int i = 0; i < lines.size(); i++) {
		    	  OrderLine line = (OrderLine) lines.elementAt(i);
		    	  String prid = getProdId(line.getToode());
		         order_xml = order_xml + "<row>";
		         order_xml = order_xml +  "<RN_VEIDS>0</RN_VEIDS> ";
		         order_xml = order_xml +  "<PK_NOM>" + prid + "</PK_NOM>";
		          //  <!--KODS>113</KODS-->
		          // <!--BAR_KODS>4751012090010</BAR_KODS-->
		         order_xml = order_xml +  "<DAUDZ>" + line.getKogus() + "</DAUDZ>";
		         //   <TEKSTS>Rindā Piezīmes</TEKSTS>
		         //  <TEMPERAT>Rindā raksturojums</TEMPERAT>
			      order_xml = order_xml +  "<V_KODS>" + line.getUnit() + "</V_KODS>";
			      if(line.getDiscount() == -2) {
			    	  order_xml = order_xml +"<CENA>0.01</CENA>";
                      order_xml = order_xml +"<ATLAIDE>99.99</ATLAIDE>";
			      }else  if(line.getDiscount() > 0 || line.getDiscount() < -1){
                      order_xml = order_xml +"<CENA>"+ line.getPrice() + "</CENA>";
                      order_xml = order_xml +"<ATLAIDE>"+ line.getDiscount() + "</ATLAIDE>";
			      }
			      order_xml = order_xml + "</row>";
			 
			     counter++;
			         
	      }
		      
		
	 	order_xml = order_xml + "</LgPiepRows>";
	 	order_xml = order_xml + "</entity>";
	 	order_xml = order_xml + "</resource>";
	
	 	System.out.println("output " +order_xml); 
	 	
	 		
	 	try {
	 		
	 		  String fn = doknr;
		      if(doknr.trim().length()== 0){
		    	  fn =( Calendar.getInstance().getTimeInMillis() + "").substring(3);
		      }
		      
		      String fileName = escape(parent.getProps().getProperty("conv.dir")) +  "t-" + fn  +  ".xml";
		      System.out.println(fileName);
		       
		      Converter.saveFileInUTF8(fileName, order_xml);

		     
		
		   //   trouble = "IMPORTED ORDER \n" + order_xml;
		      
		      if(parent.getProps().getProperty("smtphost") != null) {
				     Agent ag = new Agent(agg);
				     System.setProperty("mail.smtps.ssl.protocols", "TLSv1.2");
				      ag.setName(agg);
				    //   Converter.sendCommentEmail("New Order " + comm, null, doknr, cukood, cuid.getName(), null, false, ag, parent, null);
				     }
		      if("true".equals(parent.getProps().getProperty("testing"))){
			 		System.out.println("Testing ");
		    	  System.exit(0);
		      }
		      
		    fileName = escape(parent.getProps().getProperty("conv.dir")) +  "t-"  + fn  +  "-response.xml";
		    System.out.println(fileName);
	 		String xml = getWeb(order_xml , "DokNr:" + order.getDokNr() + " Company:" + cukood);		
	 		Converter.saveFileInUTF8(fileName, xml );
	 	
	 		String    xml2 = getWebConfirm(xml, getDateNiceString(cal));
  		    fileName = escape(parent.getProps().getProperty("conv.dir")) +  "t-X"  + fn  +  "-response.xml";
		  	Converter.saveFileInUTF8(fileName, xml2 );
		  	
		  	
	      setNumAddedLines(counter); 
	      
	    
	 	
	 	} catch (Exception e) {
	 		e.printStackTrace();
	 		
	 	
	 	//  System.exit(0);
	 	}
	 	
        }else {
        }
	 	
		} catch (Exception e) {
			e.printStackTrace();

		 	  trouble = "NOT IMPORTED ORDER \n" + order.getDokNr();
		 //	  System.exit(0);
		}
		
	 }

  
  private String escape(String s){
    if (s == null) return s;
    StringBuffer sb = new StringBuffer();
    for (int i = 0 ; i < s.length() ; i++){
      char c = s.charAt(i);
      if (c == '&'){
        sb.append("&amp;");
      } else if (c == '<'){
        sb.append("&lt;");
      } else if (c == '>'){
        sb.append("&gt;");
      } else if (c == '\n'){
        sb.append(" ");
      } else {
        sb.append(c);
      }
    }
    return sb.toString();
  }

 
  public String getDriverVersion(){
    return "HorizonSmilImport";
  }

 
  
  public boolean isAmount(){
          return isAmount;
  }

  /**
  *
  * @param aUseEAN - the new value for useEAN
  */
  public void setAmount(boolean aAmount){
           isAmount= aAmount;
  }

  private String trouble = null;
  private int counter = 0;
  private ImportPanel parent;
  private boolean isAmount = false;

public String getTrouble() {
	// TODO Auto-generated method stub
	return trouble;
}
  
}
