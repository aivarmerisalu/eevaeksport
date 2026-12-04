package eevaeksport.imp.driver;

import java.io.BufferedReader;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLEncoder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.sql.SQLException;
import java.util.Calendar;
import java.util.Date;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Properties;
import java.util.StringTokenizer;
import java.util.TreeMap;
import java.util.Vector;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.apache.log4j.Category;
import org.apache.log4j.PropertyConfigurator;
import org.w3c.dom.Document;
import org.w3c.dom.Node;

import ee.mobilejava.earve.GenericDOM;
import eevaeksport.Agent;
import eevaeksport.Customer;
import eevaeksport.Email;
import eevaeksport.MatrixLine;
import eevaeksport.Product;
import eevaeksport.driver.Toode;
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

public class DirectoCombiImportDriver extends AbstractImportDriver{

  static Category log = Category.getInstance(IceAxaImportDriver.class.getName());

  public DirectoCombiImportDriver(ImportPanel parent) {
    this.parent = parent;
    PropertyConfigurator.configure("log4j.properties");

    tobisDataDir = parent.getProps().getProperty("tobislv.data.dir");
    
    eans = new TreeMap();
    eansT = new TreeMap();
    
    company = parent.getProps().getProperty("company");
    companyT = parent.getProps().getProperty("companyT");
    
    kliendid = getCustomers(null);
    kliendidT = getCustomersT(null);
    
    tooted = this.getProducts();
    tootedT = this.getProductsT();

    grupid = this.getProdGroups(); 
    grupidT = this.getProdGroupsT(); 
     
    logurl = "https://login.directo.ee/xmlcore/";
    if( parent.getProps().getProperty("logurl") != null){
    	  logurl = parent.getProps().getProperty("logurl");
    }
    if( "true".equals(parent.getProps().getProperty("testing"))){
    	testing = true;
    }
  	System.out.println("testing " + testing);  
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
			signatures = (Vector) Converter.readObject("signatures.vec");
		}

		
	} catch (Exception e) {
		signatures = new Vector();
	}

	}


  private String tobisDataDir = null;
  String logurl = null;
  boolean testing = false;
        
      private static final Path FILE_PATH = Paths.get("ordernum.txt");
      private static final long DEFAULT_START_NUMBER = 9000000L; // Change this as needed

      /**
       * Retrieves the next order number, increments it, and saves it back to the file.
       * 
       * @return The next order number to use.
       */
      public static synchronized long getNextOrderNumber() {
          long currentNumber = getCurrentOrderNumber();
          long nextNumber = currentNumber + 1;
          saveOrderNumber(nextNumber);
          return nextNumber;
      }

      /**
       * Reads the current order number from the file. 
       * If the file doesn't exist or is empty, it initializes it with the default start number.
       */
      public static synchronized long getCurrentOrderNumber() {
          if (!Files.exists(FILE_PATH)) {
              saveOrderNumber(DEFAULT_START_NUMBER);
              return DEFAULT_START_NUMBER;
          }
          
          try {
        	  byte[] bytes = Files.readAllBytes(FILE_PATH);
              String content = new String(bytes, StandardCharsets.UTF_8).trim();
              if (content.isEmpty()) {
                  saveOrderNumber(DEFAULT_START_NUMBER);
                  return DEFAULT_START_NUMBER;
              }
              return Long.parseLong(content);
          } catch (IOException | NumberFormatException e) {
              // Fallback in case of read error or corrupted text file
              System.err.println("Error reading order number file. Resetting to default.");
              saveOrderNumber(DEFAULT_START_NUMBER);
              return DEFAULT_START_NUMBER;
          }
      }

      /**
       * Programmatically sets the order number. 
       * (Optional: You can also just open ordernum.txt and edit it manually).
       */
      public static synchronized void setOrderNumber(long newNumber) {
          saveOrderNumber(newNumber);
      }

      private static void saveOrderNumber(long number) {
          try {
              byte[] bytes = String.valueOf(number).getBytes(StandardCharsets.UTF_8);
              Files.write(
                  FILE_PATH, 
                  bytes, 
                  StandardOpenOption.CREATE, 
                  StandardOpenOption.TRUNCATE_EXISTING
              );
          } catch (IOException e) {
              throw new RuntimeException("Failed to save order number to file", e);
          }
      }
  
  
  
 private Vector splitOrder (Order order){
 	  
 	  Vector result = new Vector();

 	  if (order.getDokNr() == null || order.getDokNr().trim().length() == 0){
 		  order.setDokNr((Calendar.getInstance().getTimeInMillis() + "").substring(3));
 	  }
 	
 	  Order ordS0 = new Order(order.getCompany(),order.getAgentFirstName());
 	  Order ordSG = new Order(order.getCompany(),order.getAgentFirstName());
 	 

 	  ordS0.setAgentCode(order.getAgentCode());
 	  ordS0.setDokNr(order.getDokNr());
 	  ordS0.setCompName(order.getShipMode());
 	  ordS0.setShipDateUsed(order.isShipDateUsed());
 	  ordS0.setShipCal(order.getShipCal().getTimeInMillis() +"");
 	  ordS0.setStatus(order.getStatus());
 	  ordS0.setInfo(order.getInfo());
 	  ordS0.setDealer("Getz");
 	  ordS0.setTeostaja(order.getTeostaja());
	  ordS0.setPaymTerm(order.getPaymTerm());
 	  
 	  ordSG.setAgentCode(order.getAgentCode());
 	  ordSG.setDokNr(order.getDokNr());
 	  ordSG.setCompName(order.getShipMode());
 	  ordSG.setShipCal(order.getShipCal().getTimeInMillis() +"");
 	  ordSG.setStatus(order.getStatus());
 	  ordSG.setShipDateUsed(order.isShipDateUsed());
 	  ordSG.setInfo(order.getInfo());
 	  ordSG.setDealer("Tobis");
 	  ordSG.setTeostaja(order.getTeostaja());
	  ordSG.setPaymTerm(order.getPaymTerm());
 	  


 	  Vector lines = order.getOrderLines();
 	  Enumeration enumr = lines.elements();
 	  while  (enumr.hasMoreElements()){
 		  OrderLine lin = (OrderLine)enumr.nextElement();
 		  
 		    if(lin.getToode().startsWith("TB_")){
 		     	ordSG.add(lin.getToode(), lin.getKogus(), lin.getBonus(), lin.getDiscount(), lin.getPl()+"", lin.getPrice(),
 		     			lin.getTooteNimi(), lin.getUnit(), lin.getPartii(),lin.getEAN(),null,null,lin.docType);
 		    	ordSG.setDokNr(order.getDokNr().substring( 0,order.getDokNr().length()-1) + "G");
 			    ordSG.setReference(order.getReference());
 		     } else {
 		    	   ordS0.add(lin.getToode(), lin.getKogus(), lin.getBonus(), lin.getDiscount(), lin.getPl()+"", lin.getPrice(),
 			     			lin.getTooteNimi(), lin.getUnit(), lin.getPartii(),lin.getEAN(),null,null,lin.docType);
 			     	ordS0.setDokNr(order.getDokNr());
 			     	ordS0.setReference(order.getReference()); 
 			 }
 		  
 	  }
 	  

 	  if(ordS0.getOrderLines() != null && ordS0.getOrderLines().size()>0){
 		  result.add(ordS0);  
 	  }

 	  if(ordSG.getOrderLines() != null && ordSG.getOrderLines().size()>0){
 		  result.add(ordSG);  
 	  }
 	  
 	 System.out.println("Result =" +order.getDokNr()
 			 + " "+ result.size());
 	 //System.exit(0);
 	  return result ;
   }


  
  private void sendCommentEmail(String comment1 ,String comment2,String doknr,String custid, String nimi , String chain, boolean price, Agent ag ,ImportPanel parent){
	   	try{
	   		String comment = null ;
	   		if(comment1 != null && comment1.trim().length() > 0) {
	   			comment = "Comment : " + comment1 + "\n\n" ;
	   		}
	   		
	   		if(comment2 != null && comment2.trim().length() > 0) {
	   			if(comment == null) {
	   				comment = "";
	   			}
	   			
	   			comment = comment + "Price info : " + comment2 + "\n" ;
	   		}
	   		
	   		
	   		if(comment == null) {
	   			comment = "";
	   		}
	   			
	   			//System.out.println(comment);
	   			Email mail = new Email(null);
		  		   
	   			
	                mail.setSMTP(parent.getProps().getProperty("smtphost"));
	                if(parent.getProps().getProperty("smtpuser") != null)
	                mail.setUser(parent.getProps().getProperty("smtpuser"));
	                
	                if(parent.getProps().getProperty("smtppass") != null)
	                mail.setPass(parent.getProps().getProperty("smtppass"));
	                
	                if(parent.getProps().getProperty("smtpport") != null)
	                mail.setPort(parent.getProps().getProperty("smtpport"));
	                
		  	  		mail.setFilesTo(parent.getProps().getProperty("operatoremail"));
		  	  		mail.setFrom(parent.getProps().getProperty("from"));
		  	  		String agent = "";
		  	  	if(ag != null) {
		  	  		agent = ag.getName() ;
		  	  	}
		  	  		mail.setSubjectFilesTo("Order info : "+ agent + " " + custid + " " + nimi);
		  	  		String lisa = "";
		  	  		
		  	  		mail.setEncoding("utf-8");
		  	  		
		  	  		
		  	  		mail.setBodyHtml( "Customer code : " + custid +  "<br>Customer Name : " + nimi + "<br>" +
		  	  			    "Manager : " + agent + "<br><br>" + comment.replaceAll("\n", "<br>") + lisa  + "<br><br>");
		  	  		//mail.setBody("\nOrder :" +  doknr + " \nCustomer code :" + custid +  "\nCustomer Name :" + nimi + "\n" +
		  	  			//    "Manager :" + agent + "\n" +  "\n" + lisa + comment + "\n\n.");
		  	  		mail.setSendNotice(false);
		  	  		
		  	  		mail.send();
		  	  		System.out.println("\nOrder Comment " +  doknr + " " + lisa + custid + " "+ nimi + " " + agent + "\n\n" +
		  	  				  "\n >>>>>" + comment + "<<<<<");
		  				
	   		
		  	
		  			}catch(Exception e){
		  			e.printStackTrace();	
		  			}
		  	
	   }
  
  public TreeMap getProducts(){

	    TreeMap tm = new TreeMap();
	     
	     try {
	 
	    	   FileReader fr = new FileReader(getDir() + "tooted.xml");
	           BufferedReader reader = new BufferedReader(fr);
	         String line = null;

	          while((line = reader.readLine()) != null  ){
	        	  if((line.trim().length()) > 50){
	        	  int len = line.indexOf("code=");
	        	  String id   = line.substring(len + 6);
	      	      Product prod = new Product(id.substring(0,id.indexOf("\"")));
	      	      len = line.indexOf("default_name=");
	      	     String name   = line.substring(len + 14);
	      	    prod.setName(deCode(name.substring(0,name.indexOf("\""))));
	      	  len = line.indexOf("base_price=");
	      	   if(len != -1){
	      		 String price   =  line.substring(len + 12);  
	       	    prod.setPrice(Double.parseDouble(price.substring(0,price.indexOf("\""))));//hulgihind      	    
	      	   }
	      	    
	      	 
	      	   
	      	    
	    	 len = line.indexOf("purchase_price=");
	      	 if(len != -1){
		      		String price   =  line.substring(len + 16);  
		      	    prod.setInCases(Double.parseDouble(price.substring(0,price.indexOf("\""))));// ostuhind
	      	 }
	      	    
	      	 len = line.indexOf("class=");
      	 	 if(len != -1){
      	 	     String grupp   = line.substring(len + 7);  
     	          prod.setGroup(grupp.substring(0,grupp.indexOf("\"")));
      	 	 }    
	      	 
      	 	 
      	 	 len = line.indexOf("stripe_code=");
       	    if(len != -1){
       	    	 String ean   = line.substring(len + 13);
       	    	 ean = ean.substring(0,ean.indexOf("\""));
           	     prod.setEAN(ean);
           	     eans.put(ean, prod.getID());
           	}
       	   
	      	 
	      	     tm.put(prod.getID(),prod);	
	          }	   
	          }
        	  
	    
	     } catch (Exception e){
	       e.printStackTrace();
	     }
	     return tm;
	   }

  public TreeMap getProductsT(){

	    TreeMap tm = new TreeMap();
	     
	     try {
	 
	    	   FileReader fr = new FileReader(this.tobisDataDir + "tooted.xml");
	           BufferedReader reader = new BufferedReader(fr);
	         String line = null;

	          while((line = reader.readLine()) != null  ){
	        	  if((line.trim().length()) > 50){
	        	  int len = line.indexOf("code=");
	        	  String id   = line.substring(len + 6);
	      	      Product prod = new Product(id.substring(0,id.indexOf("\"")));
	      	      len = line.indexOf("default_name=");
	      	     String name   = line.substring(len + 14);
	      	    prod.setName(deCode(name.substring(0,name.indexOf("\""))));
	      	  len = line.indexOf("base_price=");
	      	   if(len != -1){
	      		 String price   =  line.substring(len + 12);  
	       	    prod.setPrice(Double.parseDouble(price.substring(0,price.indexOf("\""))));//hulgihind      	    
	      	   }
	      	    
	      	 
	      	   
	      	    
	    	 len = line.indexOf("purchase_price=");
	      	 if(len != -1){
		      		String price   =  line.substring(len + 16);  
		      	    prod.setInCases(Double.parseDouble(price.substring(0,price.indexOf("\""))));// ostuhind
	      	 }
	      	    
	      	 len = line.indexOf("class=");
    	 	 if(len != -1){
    	 	     String grupp   = line.substring(len + 7);  
   	          prod.setGroup(grupp.substring(0,grupp.indexOf("\"")));
    	 	 }    
	      	 
    	 	 
    	 	 len = line.indexOf("stripe_code=");
     	    if(len != -1){
     	    	 String ean   = line.substring(len + 13);
     	    	 ean = ean.substring(0,ean.indexOf("\""));
         	     prod.setEAN(ean);
         	     eansT.put(ean, prod.getID());
         	}
     	   
	      	 
	      	     tm.put(prod.getID(),prod);	
	          }	   
	          }
      	  
	    
	     } catch (Exception e){
	       e.printStackTrace();
	     }
	     return tm;
	   }


  
  private String company = null;
  private String companyT = null;

  private String getDir(){
	     String dir = parent.getProps().getProperty("readin");
	     if (!(dir.endsWith("/") || (dir.endsWith("\\")))) dir = dir + "/";
	     return dir;
	   }

  private Node getNode(Node rt, String s){
	    return GenericDOM.getNode(rt, s);
	  }
	  
  
  public static String deCode(String res ){
	return Converter.deCode(res);
}
  

	  private FileInputStream getCleanInputStream(File xmlFile)throws FileNotFoundException, IOException {
		FileInputStream in = new FileInputStream(xmlFile);
		int bomKount = getBOMCount(xmlFile);
		if (bomKount > 0) {
		byte[] buf = new byte[bomKount];
		in.read(buf);
		}
		return in;
		}

	  
	  private int getBOMCount(File xmlFile) throws FileNotFoundException,
	  IOException {
	  DataInputStream din = new DataInputStream(new FileInputStream(xmlFile));
	  int bomKount = 0;
	  byte b = din.readByte();
	  while (b < 0) {
	  bomKount++;
	  b = din.readByte();
	  }
	  din.close();
	//   System.out.println("Skipping BOM, " + bomKount + " bytes");
	  return bomKount;
	  } 
	  
	  
  
	  public Vector getFixedAssortmentData() {
	       Vector lines = new Vector();
	       
	       try {
	   		  File f = new File (getDir() + "hinnakiri.xml");
	   		  System.out.println("siin matix");
	   	     DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
	   	     DocumentBuilder db;
	   		db = dbf.newDocumentBuilder();      	
	       	FileInputStream in = getCleanInputStream(f);
	       	String handler = null;
	           Document doc = db.parse(in,handler);
	           Node root = getNode(doc, "transport");      
	      
	       	Node read = getNode(root, "priceformulas");
	           for (int i = 0; i < read.getChildNodes().getLength(); i++){
	           	  Node rida = read.getChildNodes().item(i);
	           	  try{
	           		  if(rida.getNodeName().equals("priceformula")){
	           			
	           			 String custID = " ";
	                     String clGroup = " ";
	                     String prodID = " ";
	                     String prodGroup = " ";
	                     String start = " ";
	                     String end = " ";
	                     MatrixLine mline = new MatrixLine();
	                    try{
	                    	 try{
	                    	     clGroup = rida.getAttributes().getNamedItem("code").getNodeValue();
	                           }catch(Exception aa){}
	                    	 try{
		                         prodID =  rida.getAttributes().getNamedItem("item").getNodeValue();  
	                    	   }catch(Exception aa){ }
	                    	 try{
	                             prodGroup =  rida.getAttributes().getNamedItem("class").getNodeValue();
	                    	  }catch(Exception aa){ }
	                    	  try{
		                             start =  rida.getAttributes().getNamedItem("start_date").getNodeValue();
		                    	  }catch(Exception aa){ }
		                    	  try{
			                             end =  rida.getAttributes().getNamedItem("end_date").getNodeValue();
			                    	  }catch(Exception aa){ }
	                    	  
	                         String mode = rida.getAttributes().getNamedItem("what").getNodeValue();
	                        
	                         try{
	                        double value = Double.parseDouble(rida.getAttributes().getNamedItem("discount").getNodeValue());
	                        mline.setDiscount(value);
	                         }catch(Exception aa){ }
	                         mline.setProdLevel(mode);
	                       
	                         
	                         if (custID != null && custID.trim().length() > 0) {
	                           mline.setCustID(custID.trim());
	                         }
	                         if (clGroup != null
	                             && clGroup.trim().length() > 0) {
	                           mline.setCliGroup(clGroup.trim());
	                         }

	                         if (prodID != null && prodID.trim().length() > 0) {
	                           mline.setProdID(prodID.trim());
	                         }
	                         
	                         if (mline.getProdID() == null && prodGroup != null
	                             && prodGroup.trim().length() > 0) {
	                           mline.setProdGroup(prodGroup);
	                         }   
	                         
	                         if(start != " " && end != " "){
	                        	 mline.setStartDate(start);
	                        	 mline.setEndDate(end);
	                             Date alg = getCalXML(start); 
	                             Date lopp = getCalXML(end); 
	                             
	                             if(alg.before(new Date()) && lopp.after(new Date())){
	                            	
	                            	 lines.add(mline);	
	                             }
	                           
	                         }else{
	                        	 lines.add(mline);	
	     	                 }
	                    
	                    }catch(Exception e){
	                    	e.printStackTrace();
	                    }
	                    
	                   }
	                	
	           	  }catch(Exception e){
	           		  e.printStackTrace();
	           	  }
	                
	           }
	           
	   	}catch(Exception e){
	   		e.printStackTrace();
	   	}
	       
	    System.out.println("siin matix" + lines.size());
	       return lines;
	 }
	  
	  
	  
	  private Date getCalXML(String ss){
		  Calendar cc = Calendar.getInstance();
		  	
		  	cc.set(Calendar.YEAR,Integer.parseInt(ss.substring(0,4)));
		  	cc.set(Calendar.MONTH,Integer.parseInt(ss.substring(5,7))-1);
		  	cc.set(Calendar.DATE,Integer.parseInt(ss.substring(8,10)));
		     
		  	return cc.getTime() ;
		  		
	  }

      private HashMap tobisCustCodes = null;
	  
  
  public TreeMap getCustomers(Agent agent){
	     TreeMap tm = new TreeMap();
	     impCodes =new TreeMap();

	      tobisCustCodes = new HashMap();
	   
	   try {
	 		  File f = new File (getDir() + "kliendid.xml");
	 	     DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
	 	     DocumentBuilder db;
	 		db = dbf.newDocumentBuilder();      	
	     	FileInputStream in = getCleanInputStream(f);
	     	String handler = null;
	         Document doc = db.parse(in,handler);
	         Node root = getNode(doc, "transport");      
	      //   System.out.println(root);
	     	Node read = getNode(root, "customers");
	     	//System.out.println("ridu  " + read.getChildNodes().getLength() + read.toString());
	         for (int i = 0; i < read.getChildNodes().getLength(); i++){
	         	  Node rida = read.getChildNodes().item(i);
	         	  try{
	         		  String id =  rida.getAttributes().getNamedItem("code").getNodeValue();
	         		  Customer customer = new Customer(id);

	         		  String name =  rida.getAttributes().getNamedItem("name").getNodeValue();
	         		  customer.setName(deCode(name));
	         		  try{ 
	         		 String aadr =  rida.getAttributes().getNamedItem("send_address_street").getNodeValue(); 
	         		  customer.setAddress(deCode(aadr));
	         	  }catch(Exception e){
	         		  
	         		  try{ 
	 	         		 String aadr =  rida.getAttributes().getNamedItem("address_street").getNodeValue(); 
	 	         		  customer.setAddress(deCode(aadr));
	         		 }catch(Exception ee){

		         		 customer.setAddress(""); 
	         		 }
         		  }
	         		  try{
		         			 String city =  rida.getAttributes().getNamedItem("send_address_county").getNodeValue() ;         	
			         		  customer.setCity(city);
		         		  }catch(Exception e){
		         			 try{
			         			 String city =  rida.getAttributes().getNamedItem("address_county").getNodeValue() ;         	
				         		  customer.setCity(city);
		         			}catch(Exception es){

			         			  customer.setCity("");	
		         			}
		         		  }
	         		
	         		 try{
	         			 String country =  rida.getAttributes().getNamedItem("country_id").getNodeValue() ;         	
		         		 if(country.equals("1")) { 
	         			     customer.setVAT(0);
		         		  } else {
		         			 customer.setVAT(1); 
		         		  }
	         			  
	         		  }catch(Exception e){
	         			 try{
		         			 String city =  rida.getAttributes().getNamedItem("address_county").getNodeValue() ;         	
			         		  customer.setCity(city);
	         			}catch(Exception es){

		         			  customer.setCity("");	
	         			}
	         		  }
         		
	         		  
	         		  try{
	         			 String price_list =  rida.getAttributes().getNamedItem("price_list").getNodeValue() ;         	
		         		  customer.setGroup(deCode(price_list));
	         	  
	         		  }catch(Exception e){
	         			  
	         		  }
	         		
	         		 String salesman  = rida.getAttributes().getNamedItem("salesman").getNodeValue(); 
	         		      customer.addAgent(new Agent(deCode(salesman)));
	                 //System.out.println(rida.getChildNodes().getLength());
	                 
	                 for(int ii = 0;ii<rida.getChildNodes().getLength();ii++){
	                	 Node nn = rida.getChildNodes().item(ii);
	                	 if(nn.getNodeName().equals("data") && nn.getAttributes().getNamedItem("code").getNodeValue().equals("IIMP")){
	                	  	
	       	                impCodes.put( nn.getAttributes().getNamedItem("content").getNodeValue(),customer.getID());		 
	                	 }
	                 }
	         		      try{
	         		    	Node contact = getNode(rida,"contact");
	         		    	String contact_name  = contact.getAttributes().getNamedItem("name").getNodeValue();
	         		    	customer.setInfo(contact_name);
	         		    	
	         		    	String contact_phone  = contact.getAttributes().getNamedItem("telephone").getNodeValue();
	         		    	customer.setPersonalData(contact_phone);
	         		    	
	         		      }catch (Exception e){
	         		    	// e.printStackTrace();
	         		    	 customer.setInfo("");
	         		      }
	         		      
	         		     for (int re = 0; re < rida.getChildNodes().getLength(); re++){
         					 Node nn2 = rida.getChildNodes().item(re);
         					 
         					if("data".equals(nn2.getNodeName())) {
         					if("CUST_CODE_IN_TOBISLV".equals(nn2.getAttributes().getNamedItem("code").getNodeValue())) {
         					String dirTobCode = nn2.getAttributes().getNamedItem("content").getNodeValue();
							//System.out.println(" dirTobCode " + dirTobCode);
							this.tobisCustCodes.put(id, dirTobCode);
							
																				
                             }
         				   }
         				 }
		         		  
	         		      
	         		     tm.put(customer.getID(), customer);
	                      
	         	  }catch(Exception e){
	         		  
	         	  }
	              
	         }
	         
	 	}catch(Exception e){
	 		e.printStackTrace();
	 	}   
	 	//System.out.println("ImpCodes " + impCodes.toString());
	 	
  return tm;
}

  
  public TreeMap getCustomersT(Agent agent){
	     TreeMap tm = new TreeMap();
	     impCodes =new TreeMap();
	   
	   try {
	 		  File f = new File (tobisDataDir  + "kliendid.xml");
	 	     DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
	 	     DocumentBuilder db;
	 		db = dbf.newDocumentBuilder();      	
	     	FileInputStream in = getCleanInputStream(f);
	     	String handler = null;
	         Document doc = db.parse(in,handler);
	         Node root = getNode(doc, "transport");      
	      //   System.out.println(root);
	     	Node read = getNode(root, "customers");
	     	//System.out.println("ridu  " + read.getChildNodes().getLength() + read.toString());
	         for (int i = 0; i < read.getChildNodes().getLength(); i++){
	         	  Node rida = read.getChildNodes().item(i);
	         	  try{
	         		  String id =  rida.getAttributes().getNamedItem("code").getNodeValue();
	         		  Customer customer = new Customer(id);

	         		  String name =  rida.getAttributes().getNamedItem("name").getNodeValue();
	         		  customer.setName(deCode(name));
	         		  try{ 
	         		 String aadr =  rida.getAttributes().getNamedItem("send_address_street").getNodeValue(); 
	         		  customer.setAddress(deCode(aadr));
	         	  }catch(Exception e){
	         		  
	         		  try{ 
	 	         		 String aadr =  rida.getAttributes().getNamedItem("address_street").getNodeValue(); 
	 	         		  customer.setAddress(deCode(aadr));
	         		 }catch(Exception ee){

		         		 customer.setAddress(""); 
	         		 }
      		  }
	         		  try{
		         			 String city =  rida.getAttributes().getNamedItem("send_address_county").getNodeValue() ;         	
			         		  customer.setCity(city);
		         		  }catch(Exception e){
		         			 try{
			         			 String city =  rida.getAttributes().getNamedItem("address_county").getNodeValue() ;         	
				         		  customer.setCity(city);
		         			}catch(Exception es){

			         			  customer.setCity("");	
		         			}
		         		  }
	         		
	         		 try{
	         			 String country =  rida.getAttributes().getNamedItem("country_id").getNodeValue() ;         	
		         		 if(country.equals("1")) { 
	         			     customer.setVAT(0);
		         		  } else {
		         			 customer.setVAT(1); 
		         		  }
	         			  
	         		  }catch(Exception e){
	         			 try{
		         			 String city =  rida.getAttributes().getNamedItem("address_county").getNodeValue() ;         	
			         		  customer.setCity(city);
	         			}catch(Exception es){

		         			  customer.setCity("");	
	         			}
	         		  }
      		
	         		  
	         		  try{
	         			 String price_list =  rida.getAttributes().getNamedItem("price_list").getNodeValue() ;         	
		         		  customer.setGroup(deCode(price_list));
	         	  
	         		  }catch(Exception e){
	         			  
	         		  }
	         		
	         		 String salesman  = rida.getAttributes().getNamedItem("salesman").getNodeValue(); 
	         		      customer.addAgent(new Agent(deCode(salesman)));
	                 //System.out.println(rida.getChildNodes().getLength());
	                 
	                 for(int ii = 0;ii<rida.getChildNodes().getLength();ii++){
	                	 Node nn = rida.getChildNodes().item(ii);
	                	 if(nn.getNodeName().equals("data") && nn.getAttributes().getNamedItem("code").getNodeValue().equals("IIMP")){
	                	  	
	       	                impCodes.put( nn.getAttributes().getNamedItem("content").getNodeValue(),customer.getID());		 
	                	 }
	                 }
	         		      try{
	         		    	Node contact = getNode(rida,"contact");
	         		    	String contact_name  = contact.getAttributes().getNamedItem("name").getNodeValue();
	         		    	customer.setInfo(contact_name);
	         		    	
	         		    	String contact_phone  = contact.getAttributes().getNamedItem("telephone").getNodeValue();
	         		    	customer.setPersonalData(contact_phone);
	         		    	
	         		      }catch (Exception e){
	         		    	// e.printStackTrace();
	         		    	 customer.setInfo("");
	         		      }
	         		      
	         		     tm.put(customer.getID(), customer);
	                      
	         	  }catch(Exception e){
	         		  
	         	  }
	              
	         }
	         
	 	}catch(Exception e){
	 		e.printStackTrace();
	 	}   
	 	//System.out.println("ImpCodes " + impCodes.toString());
	 	
return tm;
}

  
  
  
  public String getImportFile(){
	    return parent.getProps().getProperty("imp.read");
	  }

  
  public TreeMap getList(){
	  TreeMap companies = new TreeMap();
	    File file = new File("klient" + File.separator + "klient.txt");
	    try{
	      BufferedReader reader = new BufferedReader(new FileReader(file));
	      String s = null;
	      while((s = reader.readLine()) != null){
	        StringTokenizer st = new StringTokenizer(s, ";");
	        if (st.hasMoreTokens()){
	          String compID = st.nextToken();
	          if (compID.trim().equals("")){
	          compID =null;
	          }
	          String name = null;
	          if (compID!= null){
	            name = st.nextToken();
	            companies.put(compID, name);
	          }
	         }
	      }
	    } catch (IOException e){
	      parent.showError(e);
	    }
	    return companies;
	  }
  
  
  public String identifyCustomer(String id,String regnr)  {
	  
	  if(regnr != null && impCodes.get(regnr.trim()) != null){
		  return impCodes.get(regnr.trim()) + "";
	  }  

	  if(id != null && impCodes.get(id.trim()) != null){
		  return impCodes.get(id.trim()) + "";
	  }
	  
	  if(kliendid.get(id) != null){
		  return id;
	  }
	  
	  if(regnr != null && kliendid.get(regnr) != null){
		  return regnr;
	  }
	  
	 // System.out.println("imp '" + id + "' '" + regnr + "' " + impCodes.get(id.trim()) );
	//  System.exit(0);

	  
    return null;
  }


  
  public String identifyProduct(String ean, String prodID) throws SQLException{ 
	  
	  if(eans.get(ean) != null){
		  return eans.get(ean) + "";
	  }
	  
	  if(ean != null && eans.get(ean.trim()) != null){
		  return eans.get(ean.trim()) + "";
	  }
    return null;
}
  
  

  public void makeOrder(Order order) throws SQLException{
       counter = 0;
       
       
       if (signatures == null){
       	   signatures = new Vector();
          }
    	  
    	  String signature = order.getSignature();
    	  if(signatures.contains(signature)){
    		  this.trouble = "REPRETEATING ORDER agent :" + order.getAgent() + " customer :" 
    	  + Converter.deCode(order.getCompany()) ;
    	
    	  } else {
    	
       Vector splitted =  splitOrder(order);
	 	  Enumeration en = splitted.elements();
	 	  while(en.hasMoreElements()){
	 		  Order ord = (Order)en.nextElement();
	 			  makeOutput(ord);  
		    }
	 	 signatures.add(signature);
	 	 
    	  }
    	  try {
  			Converter.saveObject(signatures, "signatures.vec");
  		} catch (IOException e) {
  			e.printStackTrace();
  		}
  }
  
  private String getDateNiceString(Calendar cal){
	    StringBuffer sb = new StringBuffer();
	    String year =   cal.get(Calendar.YEAR) + "";
	    String month = String.valueOf(cal.get(Calendar.MONTH) + 1);
	    String day = String.valueOf(cal.get(Calendar.DAY_OF_MONTH));

	    String hour = String.valueOf(cal.get(Calendar.HOUR_OF_DAY));

	    String minute = String.valueOf(cal.get(Calendar.MINUTE));

	    String second = String.valueOf(cal.get(Calendar.SECOND));
	 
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

  
  
  private double getPrice(String toode ,String firma, Product ppp){
	
	  Customer ccc = (Customer) kliendid.get(firma);
	
	  String kgrupp = null;
	  String tgrupp = null;
	  String tm1grupp = null;
	  String tm2grupp = null;
	  if(ccc != null){
		    kgrupp = ccc.getGroup();		 
	      }
	    
	  if(ppp != null){
			tgrupp = ppp.getGroup();		 
		  }
	  
	  if(grupid.get(tgrupp) != null){
		  Toode tt = (Toode)grupid.get(tgrupp);
		  if(tt.getGr1() != null){
			  tm1grupp = tt.getGr1();
		  }
		  if(tt.getGr2() != null){
			  tm2grupp = tt.getGr2();
		  }
		  
	  }
	  Enumeration enumr = mlines.elements();
	  
	//  System.out.println("sss " + kgrupp + " tootegr " + tgrupp+ " tooteM1gr " + tm1grupp + " tooteM2gr " + tm2grupp  + " " + mlines.size());
	  
	  while (enumr.hasMoreElements()){
		  MatrixLine mm = (MatrixLine)enumr.nextElement();
		//  System.out.println("Hinnakiri leitud "  + mm.getCliGroup());
		  if(mm.getCliGroup()!= null && mm.getCliGroup().equals(kgrupp) ){
			  //leidsime rea mis on hinnakirja oma
			 // System.out.println("Hinnakiri leitud "  + mm.getCliGroup() + " tr " + mm.getProdGroup() + " tt " + mm.getProdID());
			  if (mm.getProdID() != null && mm.getProdID().equals(ppp.getID())){
				  //leidsime ka toote 

				//  System.out.println("Toode leitud "  + mm.getProdLevel());
				   String mode = mm.getProdLevel();
				   double value = mm.getDiscount();
				   
				   if(mode.equals("1")){
					   return ppp.getInCases()* (100 - value)/ 100;
				   }
				   if(mode.equals("2")){
					   return ppp.getInUnit()* (100 - value)/ 100;
				   }			   
				   if(mode.equals("3") && ppp.getPrice() > 0){
					   return ppp.getPrice()* (100 - value)/ 100;
				   }
				   if(mode.equals("8") ){
					   return value ;
				   }
				  
			  }
			  
			
			  if (mm.getProdGroup() != null && mm.getProdGroup().equals(tgrupp)){
				  //leidsime ka tootegrupi
				  System.out.println("Tootegrupp  leitud " + mm.getProdLevel() 
				  + " " + mm.getDiscount());
				   String mode = mm.getProdLevel();
				   double value = mm.getDiscount();
				   
				   if(mode.equals("1")){
					   return ppp.getInCases()* (100 - value)/ 100;
				   }
				   if(mode.equals("2")){
					   return ppp.getInUnit()* (100 - value)/ 100;
				   }			   
				   if(mode.equals("3") && ppp.getPrice() > 0){
					   return ppp.getPrice()* (100 - value)/ 100;
				   }
				   if(mode.equals("8") ){
					   return value ;
				   }  
			  }	 
			  
			  if (tm1grupp != null && mm.getProdGroup() != null && mm.getProdGroup().equals(tm1grupp)){
				  //leidsime ka tootegrupi
				  System.out.println("Tootegrupp master 1 leitud " + mm.getProdLevel());
				   String mode = mm.getProdLevel();
				   double value = mm.getDiscount();
				   
				   if(mode.equals("1")){
					   return ppp.getInCases()* (100 - value)/ 100;
				   }
				   if(mode.equals("2")){
					   return ppp.getInUnit()* (100 - value)/ 100;
				   }			   
				   if(mode.equals("3") && ppp.getPrice() > 0){
					   return ppp.getPrice()* (100 - value)/ 100;
				   }
				   if(mode.equals("8") ){
					   return value ;
				   }  
			  }
			  

			  if (tm2grupp != null && mm.getProdGroup() != null && mm.getProdGroup().equals(tm2grupp)){
				  //leidsime ka tootegrupi
				  System.out.println("Tootegrupp master 2 leitud " + mm.getProdLevel());
				   String mode = mm.getProdLevel();
				   double value = mm.getDiscount();
				   
				   if(mode.equals("1")){
					   return ppp.getInCases()* (100 - value)/ 100;
				   }
				   if(mode.equals("2")){
					   return ppp.getInUnit()* (100 - value)/ 100;
				   }			   
				   if(mode.equals("3") && ppp.getPrice() > 0){
					   return ppp.getPrice()* (100 - value)/ 100;
				   }
				   if(mode.equals("8") ){
					   return value ;
				   }  
			  }
			  
		  }
	  }
		   
	  
	  return ppp.getInUnit();
  }
  
  
  private double getPriceAction(String toode ,String firma, Product ppp){
	
	  Customer ccc = (Customer) kliendid.get(firma);
	
	  String kgrupp = null;
	  String tgrupp = null;
	  String tm1grupp = null;
	  String tm2grupp = null;
	  if(ccc != null){
		    kgrupp = ccc.getGroup();		 
	      }
	    
	  if(ppp != null){
			tgrupp = ppp.getGroup();		 
		  }
	  if(grupid.get(tgrupp) != null){
		  Toode tt = (Toode)grupid.get(tgrupp);
		  if(tt.getGr1() != null){
			  tm1grupp = tt.getGr1();
		  }
		  if(tt.getGr2() != null){
			  tm2grupp = tt.getGr2();
		  }
		  
	  }
	  Enumeration enumr = mlines.elements();
	  
	 /// System.out.println("sss " + kgrupp + " tootegr " + tgrupp+ " tooteM1gr " + tm1grupp + " tooteM2gr " + tm2grupp );
	  
	  while (enumr.hasMoreElements()){
		  MatrixLine mm = (MatrixLine)enumr.nextElement();
		  if(mm.getStartDate()!= null && mm.getStartDate().trim().length() > 1){
			
		  if(mm.getCliGroup()!= null && mm.getCliGroup().equals(kgrupp) ){
			  //leidsime rea mis on hinnakirja oma
			  System.out.println("Hinnakiri leitud "  + mm.getCliGroup() + " tr " + mm.getProdGroup() + " tt " + mm.getProdID());
			  if (mm.getProdID() != null && mm.getProdID().equals(ppp.getID())){
				  //leidsime ka toote 

				  System.out.println("Toode leitud "  + mm.getProdLevel());
				   String mode = mm.getProdLevel();
				   double value = mm.getDiscount();
				   
				   if(mode.equals("1")){
					   return ppp.getInCases()* (100 - value)/ 100;
				   }
				   if(mode.equals("2")){
					   return ppp.getInUnit()* (100 - value)/ 100;
				   }			   
				   if(mode.equals("3") && ppp.getPrice() > 0){
					   return ppp.getPrice()* (100 - value)/ 100;
				   }
				   if(mode.equals("8") ){
					   return value ;
				   }
				  
			  }
			  
			
			  if (mm.getProdGroup() != null && mm.getProdGroup().equals(tgrupp)){
				  //leidsime ka tootegrupi
				  System.out.println("Tootegrupp  leitud " + mm.getProdLevel());
				   String mode = mm.getProdLevel();
				   double value = mm.getDiscount();
				   
				   if(mode.equals("1")){
					   return ppp.getInCases()* (100 - value)/ 100;
				   }
				   if(mode.equals("2")){
					   return ppp.getInUnit()* (100 - value)/ 100;
				   }			   
				   if(mode.equals("3") && ppp.getPrice() > 0){
					   return ppp.getPrice()* (100 - value)/ 100;
				   }
				   if(mode.equals("8") ){
					   return value ;
				   }  
			  }	 
			  
			  if (tm1grupp != null && mm.getProdGroup() != null && mm.getProdGroup().equals(tm1grupp)){
				  //leidsime ka tootegrupi
				  System.out.println("Tootegrupp master 1 leitud " + mm.getProdLevel());
				   String mode = mm.getProdLevel();
				   double value = mm.getDiscount();
				   
				   if(mode.equals("1")){
					   return ppp.getInCases()* (100 - value)/ 100;
				   }
				   if(mode.equals("2")){
					   return ppp.getInUnit()* (100 - value)/ 100;
				   }			   
				   if(mode.equals("3") && ppp.getPrice() > 0){
					   return ppp.getPrice()* (100 - value)/ 100;
				   }
				   if(mode.equals("8") ){
					   return value ;
				   }  
			  }
			  

			  if (tm2grupp != null && mm.getProdGroup() != null && mm.getProdGroup().equals(tm2grupp)){
				  //leidsime ka tootegrupi
				  System.out.println("Tootegrupp master 2 leitud " + mm.getProdLevel());
				   String mode = mm.getProdLevel();
				   double value = mm.getDiscount();
				   
				   if(mode.equals("1")){
					   return ppp.getInCases()* (100 - value)/ 100;
				   }
				   if(mode.equals("2")){
					   return ppp.getInUnit()* (100 - value)/ 100;
				   }			   
				   if(mode.equals("3") && ppp.getPrice() > 0){
					   return ppp.getPrice()* (100 - value)/ 100;
				   }
				   if(mode.equals("8") ){
					   return value ;
				   }  
			  }
			  
		  }
		  }
	  }
		//System.exit(0);   
	  
	  
	  return 0;
  }

  
  private double getPriceActionT(String toode ,String firma, Product ppp){
		
	  Customer ccc = (Customer) kliendidT.get(firma);
	
	  String kgrupp = null;
	  String tgrupp = null;
	  String tm1grupp = null;
	  String tm2grupp = null;
	  if(ccc != null){
		    kgrupp = ccc.getGroup();		 
	      }
	    
	  if(ppp != null){
			tgrupp = ppp.getGroup();		 
		  }
	  if(grupidT.get(tgrupp) != null){
		  Toode tt = (Toode)grupidT.get(tgrupp);
		  if(tt.getGr1() != null){
			  tm1grupp = tt.getGr1();
		  }
		  if(tt.getGr2() != null){
			  tm2grupp = tt.getGr2();
		  }
		  
	  }
	  Enumeration enumr = mlinesT.elements();
	  
	 /// System.out.println("sss " + kgrupp + " tootegr " + tgrupp+ " tooteM1gr " + tm1grupp + " tooteM2gr " + tm2grupp );
	  
	  while (enumr.hasMoreElements()){
		  MatrixLine mm = (MatrixLine)enumr.nextElement();
		  if(mm.getStartDate()!= null && mm.getStartDate().trim().length() > 1){
			
		  if(mm.getCliGroup()!= null && mm.getCliGroup().equals(kgrupp) ){
			  //leidsime rea mis on hinnakirja oma
			  System.out.println("Hinnakiri leitud "  + mm.getCliGroup() + " tr " + mm.getProdGroup() + " tt " + mm.getProdID());
			  if (mm.getProdID() != null && mm.getProdID().equals(ppp.getID())){
				  //leidsime ka toote 

				  System.out.println("Toode leitud "  + mm.getProdLevel());
				   String mode = mm.getProdLevel();
				   double value = mm.getDiscount();
				   
				   if(mode.equals("1")){
					   return ppp.getInCases()* (100 - value)/ 100;
				   }
				   if(mode.equals("2")){
					   return ppp.getInUnit()* (100 - value)/ 100;
				   }			   
				   if(mode.equals("3") && ppp.getPrice() > 0){
					   return ppp.getPrice()* (100 - value)/ 100;
				   }
				   if(mode.equals("8") ){
					   return value ;
				   }
				  
			  }
			  
			
			  if (mm.getProdGroup() != null && mm.getProdGroup().equals(tgrupp)){
				  //leidsime ka tootegrupi
				  System.out.println("Tootegrupp  leitud " + mm.getProdLevel());
				   String mode = mm.getProdLevel();
				   double value = mm.getDiscount();
				   
				   if(mode.equals("1")){
					   return ppp.getInCases()* (100 - value)/ 100;
				   }
				   if(mode.equals("2")){
					   return ppp.getInUnit()* (100 - value)/ 100;
				   }			   
				   if(mode.equals("3") && ppp.getPrice() > 0){
					   return ppp.getPrice()* (100 - value)/ 100;
				   }
				   if(mode.equals("8") ){
					   return value ;
				   }  
			  }	 
			  
			  if (tm1grupp != null && mm.getProdGroup() != null && mm.getProdGroup().equals(tm1grupp)){
				  //leidsime ka tootegrupi
				  System.out.println("Tootegrupp master 1 leitud " + mm.getProdLevel());
				   String mode = mm.getProdLevel();
				   double value = mm.getDiscount();
				   
				   if(mode.equals("1")){
					   return ppp.getInCases()* (100 - value)/ 100;
				   }
				   if(mode.equals("2")){
					   return ppp.getInUnit()* (100 - value)/ 100;
				   }			   
				   if(mode.equals("3") && ppp.getPrice() > 0){
					   return ppp.getPrice()* (100 - value)/ 100;
				   }
				   if(mode.equals("8") ){
					   return value ;
				   }  
			  }
			  

			  if (tm2grupp != null && mm.getProdGroup() != null && mm.getProdGroup().equals(tm2grupp)){
				  //leidsime ka tootegrupi
				  System.out.println("Tootegrupp master 2 leitud " + mm.getProdLevel());
				   String mode = mm.getProdLevel();
				   double value = mm.getDiscount();
				   
				   if(mode.equals("1")){
					   return ppp.getInCases()* (100 - value)/ 100;
				   }
				   if(mode.equals("2")){
					   return ppp.getInUnit()* (100 - value)/ 100;
				   }			   
				   if(mode.equals("3") && ppp.getPrice() > 0){
					   return ppp.getPrice()* (100 - value)/ 100;
				   }
				   if(mode.equals("8") ){
					   return value ;
				   }  
			  }
			  
		  }
		  }
	  }
		//System.exit(0);   
	  
	  
	  return 0;
  }

  
  private double getSum(Order order){
	  double res = 0;
	  
	  Vector lines = order.getOrderLines();
      for (int i = 0; i < lines.size(); i++) {

    	  OrderLine line = (OrderLine) lines.elementAt(i);
    	  Product ppp = (Product)tooted.get(line.getToode());
    	  double hind = 0;
    	  
    	  try{
    		  hind =  this.getPriceAction(line.getToode(),order.getCompany(),ppp)+ 0.0005 ;
		  }catch(Exception e){
    	  }
    	  if(hind <  0.0006){
              try{
	    		  hind =  getPrice(line.getToode(),order.getCompany(),ppp)+ 0.0005 ;
			  }catch(Exception e){
	    	  }
	     }
    		    	

hind =   Converter.Round((float)hind, 2);
    	  res = res + line.getKogus()* hind;
      }
	  
	  return res ;
  }
  
  
  public static String protectSpecialCharacters(String originalUnprotectedString) {
	    if (originalUnprotectedString == null) {
	        return null;
	    }
	    boolean anyCharactersProtected = false;

	    StringBuffer stringBuffer = new StringBuffer();
	    for (int i = 0; i < originalUnprotectedString.length(); i++) {
	        char ch = originalUnprotectedString.charAt(i);

	        boolean controlCharacter = ch < 32;
	        boolean unicodeButNotAscii = ch > 126;
	        boolean characterWithSpecialMeaningInXML = ch == '<' || ch == '&' || ch == '>';

	        if (characterWithSpecialMeaningInXML || unicodeButNotAscii || controlCharacter) {
	           // stringBuffer.append("&#" + (int) ch + ";");
	            anyCharactersProtected = true;
	        } else {
	            stringBuffer.append(ch);
	        }
	    }
	    if (anyCharactersProtected == false) {
	        return originalUnprotectedString;
	    }

	    return stringBuffer.toString();
	}
  void saveProps(Properties props, String filename, String header)
		throws IOException {
			FileOutputStream fos = new FileOutputStream(filename);
			props.save(fos, header);
			fos.close();
		}
  

  private int getNum() {
	  Properties props = new Properties();
	    try {
	      FileInputStream in = new FileInputStream("serial.txt");
	      props.load(in);
	      in.close();
	    } catch (IOException e){
	      
	      } 
	    if(props.get("doknr") == null ) {
	    	props.put("doknr", "9000001");
	    	
	    	 try {
				saveProps(props,"serial.txt","value");
			} catch (IOException e) {
				
				e.printStackTrace();
			}
	    	 return 9000000;
	    }else {
	    	int i = Integer.parseInt(props.get("doknr")+"");
	    	i++;
	    	
	    	 props.put("doknr", i+"");
		    	
	    	 try {
				saveProps(props,"serial.txt","value");
			} catch (IOException e) {
				
				e.printStackTrace();
			}
	    	 return i;
	    }
	    	
	    
	 
  }
  
  private void makeOutput(Order order){
	  boolean sendcomm = false;
	  boolean getzorder  = false;
	  if(order.getDealer().equals("Getz")) {
		  getzorder = true;
	  }
	  if("true".equals(parent.getProps().getProperty("sendemail.allorders"))) {
		  sendcomm = true;
	  }
	 	try {
	 		String ordnum = getNum()+ "";
	 		Customer ccc = (Customer)kliendid.get(order.getCompany());
	 		boolean hasTobisCust = false;
	 		if(!getzorder) {
	 			 String tcode = (String)this.tobisCustCodes.get(order.getCompany());
	 			 if(tcode != null) {
	 			   ccc = (Customer)kliendidT.get(tcode);
                   hasTobisCust = true;
	 			 }
	 			 System.out.println("TCODE " + tcode + " " + ccc + " " +order.getCompany());
		 	 }
	 		
	 		String comm = "";
	 		if(order.getInfo() != null && order.getInfo().trim().length() >0){
	 			comm = "comment=\""+ escape(order.getInfo())+ "\" " ;
	 			if(order.getStatus() > 5 && order.getStatus() != 1000){
		 			comm = "cutomer_orderno=\""+ escape(order.getInfo())+ "\" " ;
		 		}
	 		}
	 		if(order.getStatus() == 1000){
	 			comm = comm+"cutomer_orderno=\""+ order.getDokNr()+ "\" " ;
	 		}
	 		// comm = protectSpecialCharacters(comm);
	 		System.out.println("comm " + comm);
	   
	 		String gr = "";
	 		if(ccc != null && ccc.getGroup()!= null){
	 			gr = ccc.getGroup();
	 		}
	 		String adr = "";
	 		if(ccc != null && ccc.getAddress()!= null){
	 			adr = deCode(ccc.getAddress());
	 		} 
	 		
	 		String city = "";
	 		if(ccc != null && ccc.getCity()!= null){
	 			city = deCode(ccc.getCity());
	 		}
	 		
	 		String nam = "";
	 		if(ccc != null && ccc.getInfo()!= null){
	 			nam = deCode(ccc.getInfo());
	 		}
	 		String pers = "";
	 		if(ccc != null && ccc.getPersonalData()!= null){
	 			pers = deCode(ccc.getPersonalData());
	 		}
	 		double vat = 1;
	 		if(ccc != null && ccc.getVAT() == 0){
	 			vat = 0;
	 		}
	 		String lan ="LAT";
	 		
	 		String coun = "0";
	 		if(vat == 0 ) {
	 			coun = "1";
	 		}
	 		System.out.println("Comment " + comm);
	 		order.setSum(0);
	 		
	 		String ladu = "";
	 		 if("true".equals(parent.getProps().getProperty("order.setware"))) {
	 			 ladu =  "stock=\"" + parent.getProps().getProperty("stockcode") +  "\" "  ; 
	 		  }
			
	 		 if(order.getWarehouse() != null && order.getWarehouse().trim().length() >0) {
	 			 ladu =  "stock=\"" + order.getWarehouse() +  "\" "  ; 
	 		 }
	 		 String priceList = "<pricelist>" + gr + "</pricelist>";
	 		 if (order.getStatus() == 1000) {
	 			 priceList = "";
	 		 }
	 		String  order_xml = "";
	 		 if(ccc != null) {
	 	      order_xml = "<?xml version=\"1.0\" encoding=\"utf-8\"?>" + 
	          "<transport>" +
	          "<order " + 
	         "webid=\"" + ordnum + "\" " + //order.getDokNr()+
	         "webdate=\"" + getDateNiceString(Calendar.getInstance())+ "\" " +
	         "ccode=\"" +deCode(ccc.getID()) + "\" " +
	         "send_mode=\"POST\" " + 
	         "send_type=\"ALL\" " +
	         "object=\"4\" " +
             comm + 
              ladu +
	         "amount=\"" + order.getSum() + "\" " +
	         "amount_vat=\"" + (order.getSum() + order.getSum() * (0.24 * vat)) + "\" " +
	         "currency=\"EUR\" language=\"" + lan + "\">" +
	         priceList+
	     
	       
	         "<send_address>" +
	         "<street>" + adr + "</street>" +
	         "<county>" + city + "</county>" +
	         "<country>" + coun + "</country>" +
	         "</send_address>" +
	         "<contact>" +
	         "<name>" + nam + "</name>\r\n" +
	         "<phone>" + pers +"</phone>" +
	         "</contact>" +
	         "<lines>" ;
	       
	     	 Vector lines = order.getOrderLines();
		      for (int i = 0; i < lines.size(); i++) {
		    	  OrderLine line = (OrderLine) lines.elementAt(i);
		    	  String prodid = line.getToode();
		    	  Product ppp = (Product)tooted.get(prodid);
		    	  
		    	  if(!getzorder) {
		    		  prodid = prodid.substring(3);
		    		  ppp = (Product)tootedT.get(prodid);  
		    	  }
		    	  
		    	  order_xml = order_xml + "<line ";
		    	  order_xml = order_xml + "quantity=\"" + line.getKogus() + "\" ";
			      order_xml = order_xml +"pcode=\""+ Converter.deCode(prodid) + "\" ";
		    	 
			      if(line.getPartii() != null && line.getPartii().trim().length() > 0) {
			    	  order_xml = order_xml + "comment=\"" + line.getPartii() + "\" " ;
				  }
			      // order_xml = order_xml + "description=\"" + ppp.getName() + "\" " ;
		    	  double hind = 0;
		    	  if(getzorder) {
				    	  try{
				    		  hind =  this.getPriceAction(prodid,ccc.getID(),ppp)+ 0.0005 ;
						  }catch(Exception e){
				    	  }
				     } else {
				    		  try{
					    		  hind =  this.getPriceActionT(prodid,ccc.getID(),ppp)+ 0.0005 ;
							  }catch(Exception e){
					    	  }
					 }
				 // System.out.println("HindAction " + line.getToode() + " " + hind);
			    	
				  if(hind < 0.0006){
                      try{
			    		  hind =  getPrice(prodid,ccc.getID(),ppp)+ 0.0005 ;
					  }catch(Exception e){
			    	  }
			     }
		    	  
		    	System.out.println("Hind " + prodid + " " + hind);
		    	  
                  if(line.getDiscount() > 0 || order.getStatus() == 1000) {
                	  hind = line.getPrice();
                	  if (order.getStatus() != 1000) {
                		  order_xml = order_xml +"discount=\""+ line.getDiscount() +"\" ";
                	  }else {
                		  order_xml = order_xml +"discount=\"0\" ";
                	  }
                  }
                
                  if (line.getDiscount() > 0 && order.getStatus() == 0) {
    			      order_xml = order_xml +"price=\""+ Converter.Round((float)hind, 2) +"\" ";  
                   } else if(order.getStatus() == 1000) {
    			      order_xml = order_xml +"price=\""+ Converter.Round((float)hind, 2) +"\" ";  
                  }
		    	  order_xml = order_xml + "/>";
			 counter++;
	      }
	 
		      
	 	order_xml = order_xml + "</lines>";
	 	order_xml = order_xml + "</order>";
	 	order_xml = order_xml + "</transport>";
	    System.out.println("output " +order_xml); 
	 	
	 		 }
	 		
	 	try {
	 	    // Construct data
	 	    String data = URLEncoder.encode("put", "UTF-8") + "=" + URLEncoder.encode("1", "UTF-8");
	 	    data += "&" + URLEncoder.encode("what", "UTF-8") + "=" + URLEncoder.encode("order", "UTF-8");
	 	    data += "&" + URLEncoder.encode("xmldata", "UTF-8") + "=" + URLEncoder.encode(order_xml, "UTF-8");
	 	    // Send data
	 	   Converter.doTrustToCertificates();
	 	    URL url = new URL(logurl + company + "/xmlcore.asp");
	 	    if(!getzorder) {
	 	    	url = new URL(logurl + companyT + "/xmlcore.asp");
	 	    }
	 	    Boolean allorders = true;
	 	    
	 	    if(!getzorder && "true".equals(parent.getProps().getProperty("getzolny"))) {
	 	    	allorders = false;
	 	    }
	 	    if(!getzorder && !hasTobisCust ) { //kui pole tobise kliendi koodi sisestaud või pole seda klienti olemas.
	 	    	allorders = false;
	 	    }
	 	    System.out.println(url.toString());
	 	    if(!testing && allorders) {
	 	    URLConnection conn = url.openConnection();
	 	    conn.setDoOutput(true);
	 	    OutputStreamWriter wr = new OutputStreamWriter(conn.getOutputStream());
	 	    wr.write(data);
	 	    wr.flush();
	 	    

	 	    // Get the response
	 	    BufferedReader rd = new BufferedReader(new InputStreamReader(conn.getInputStream()));
	 	    String line;
	 	    String asi = "";
	 	    while ((line = rd.readLine()) != null) {
	 	        System.out.println(line);
	 	        asi = asi + "\n" + line ;
	 	    }
	 	    wr.close();
	 	    rd.close();
	 	    
	 	   String doknr = order.getDokNr();
		      String fn = doknr;
		      if(doknr.trim().length()== 0){
		    	  fn =( Calendar.getInstance().getTimeInMillis() + "").substring(3);
		      }
	 	   String fileName = escape(parent.getProps().getProperty("conv.dir")) +  "t-" + fn  +  ".txt";
		      System.out.println(fileName);
		       
		      Converter.saveFileInUTF8(fileName, asi);
		      if(asi.contains("error code") || asi.contains("credential is expired")){
		    	  trouble = "ORDER Was not Imported :" + asi;
		      }else{
		    	  trouble = null;
		      }
	 	    }
		      
	 	} catch (Exception e) {
	 		e.printStackTrace();
	 	}
       

	      
	 	
	      setNumAddedLines(counter); 
	      
	    String doknr = order.getDokNr();
	      String fn = doknr;
	      if(doknr.trim().length()== 0){
	    	  fn =( Calendar.getInstance().getTimeInMillis() + "").substring(3);
	      }
	    
	      
	      String fileName = escape(parent.getProps().getProperty("conv.dir")) +  "t-" + fn  +  ".xml";
	      System.out.println(fileName);
	       
	      Converter.saveFileInUTF8(fileName, order_xml);

	      if( sendcomm) {
	    		   Agent ag = (Agent)parent.getEksportFrame().getEksportPanel().getAgentsHash().get(order.getAgent());
	    		   System.out.println("Saadan emaili sisse");
	    	   sendCommentEmail( comm ,null,doknr,order.getCompany(),  " " + ccc.getName() , " ",false,ag,parent);
	    	 System.out.println("Saadan emaili tehstud");
	    }

		} catch (Exception e) {
			e.printStackTrace();
		}
		//System.exit(0);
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
    return "Directo";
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

  
  public TreeMap getProdGroups()  {
	     TreeMap   tm = new TreeMap();
	     
	  	try {
	  		  File f = new File (this.getDir() + "tootegrupid.xml");
	  	     DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
	  	     DocumentBuilder db;
	  		db = dbf.newDocumentBuilder();      	
	      	FileInputStream in = getCleanInputStream(f);
	      	String handler = null;
	          Document doc = db.parse(in,handler);
	          Node root = getNode(doc, "transport");      
	       //   System.out.println(root);
	      	Node read = getNode(root, "itemclasses");
	      //	System.out.println("ridu  " + read.getChildNodes().getLength() + read.toString());
	          for (int i = 0; i < read.getChildNodes().getLength(); i++){
	          	  Node rida = read.getChildNodes().item(i);
	          	  try{
	          		  if(rida.getNodeName().equals("itemclass")){
	               		 String group  = rida.getAttributes().getNamedItem("code").getNodeValue();
	               		 try{
	               			 
	               		 
	               		 String name  = rida.getAttributes().getNamedItem("default_name").getNodeValue(); 
	               		 group = deCode(group);
	               		  name  =  deCode(name);
	               		  Toode tt = new Toode (group);
	               		  
	               		 String gr  = rida.getAttributes().getNamedItem("masters").getNodeValue(); 
	               		 if(gr.indexOf(",") !=-1){
	               			//System.out.println("on rohkem " + gr);
	               			 String gr1 = gr.substring(0,gr.indexOf(","));
	               			tt.setGr1(gr1);
	               		//	System.out.println("on rohkem1 " + gr1 + " " + gr.substring(gr1.length()));
	               			if(gr.substring(gr1.length()+1).indexOf(",") != 0){
	               				String www = gr.substring(gr1.length()+1).replaceAll(",", "");
	               				if(www.trim().length() != 0){
		               				tt.setGr2(www);	
		               				//System.out.println("on rohkem2 " + tt.getGr2());
	               				}
	               				
	               				
	               			}
	               		 }else{
	               			// System.out.println("ei ole rohkem " + gr);
	               			 tt.setGr1(gr);
	               		 }
	               		 String gr2  = rida.getAttributes().getNamedItem("default_name").getNodeValue(); 
	               		
	               		 
	               		    tt.setGr1(gr2);
	                        tm.put(group, tt); 
	               		}catch (Exception ee){
	              			 
	              		 }
	          		  } 
	          		
	          	  }catch(Exception e){
	          		  e.printStackTrace();
	          		 // System.exit(0);
	          	  }
	               
	          }
	          
	  	}catch(Exception e){
	  		e.printStackTrace();
	  	}
	         return tm;
	   }

  
  
  public TreeMap getProdGroupsT()  {
	     TreeMap   tm = new TreeMap();
	     
	  	try {
	  		  File f = new File (this.tobisDataDir + "tootegrupid.xml");
	  	     DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
	  	     DocumentBuilder db;
	  		db = dbf.newDocumentBuilder();      	
	      	FileInputStream in = getCleanInputStream(f);
	      	String handler = null;
	          Document doc = db.parse(in,handler);
	          Node root = getNode(doc, "transport");      
	       //   System.out.println(root);
	      	Node read = getNode(root, "itemclasses");
	      //	System.out.println("ridu  " + read.getChildNodes().getLength() + read.toString());
	          for (int i = 0; i < read.getChildNodes().getLength(); i++){
	          	  Node rida = read.getChildNodes().item(i);
	          	  try{
	          		  if(rida.getNodeName().equals("itemclass")){
	               		 String group  = rida.getAttributes().getNamedItem("code").getNodeValue();
	               		 try{
	               			 
	               		 
	               		 String name  = rida.getAttributes().getNamedItem("default_name").getNodeValue(); 
	               		 group = deCode(group);
	               		  name  =  deCode(name);
	               		  Toode tt = new Toode (group);
	               		  
	               		 String gr  = rida.getAttributes().getNamedItem("masters").getNodeValue(); 
	               		 if(gr.indexOf(",") !=-1){
	               			//System.out.println("on rohkem " + gr);
	               			 String gr1 = gr.substring(0,gr.indexOf(","));
	               			tt.setGr1(gr1);
	               		//	System.out.println("on rohkem1 " + gr1 + " " + gr.substring(gr1.length()));
	               			if(gr.substring(gr1.length()+1).indexOf(",") != 0){
	               				String www = gr.substring(gr1.length()+1).replaceAll(",", "");
	               				if(www.trim().length() != 0){
		               				tt.setGr2(www);	
		               				//System.out.println("on rohkem2 " + tt.getGr2());
	               				}
	               				
	               				
	               			}
	               		 }else{
	               			// System.out.println("ei ole rohkem " + gr);
	               			 tt.setGr1(gr);
	               		 }
	               		 String gr2  = rida.getAttributes().getNamedItem("default_name").getNodeValue(); 
	               		
	               		 
	               		  tt.setGr1(gr2);
	                        tm.put(group, tt); 
	               		}catch (Exception ee){
	              			 
	              		 }
	          		  } 
	          		
	          	  }catch(Exception e){
	          		  e.printStackTrace();
	          		 // System.exit(0);
	          	  }
	               
	          }
	          
	  	}catch(Exception e){
	  		e.printStackTrace();
	  	}
	         return tm;
	   }

  
  
  private int counter = 0;
  private ImportPanel parent;
  private TreeMap kliendid = null;
  private TreeMap kliendidT = null;
  private TreeMap grupid = null;
  private TreeMap grupidT = null;
  private TreeMap eans = null;
  private TreeMap eansT = null;
  private TreeMap impCodes = null;
  
  
  private TreeMap tooted = null;
  private Vector mlines = null;

  private TreeMap tootedT = null;
  private Vector mlinesT = null;
  private boolean isAmount = false;

  public String getTrouble() {
		return trouble;
	}

  private String trouble = null;

  
}
